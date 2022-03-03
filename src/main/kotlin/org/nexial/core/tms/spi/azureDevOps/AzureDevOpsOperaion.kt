@file:Suppress("UNCHECKED_CAST")

package org.nexial.core.tms.spi.azureDevOps

import org.apache.commons.collections4.CollectionUtils
import org.apache.commons.lang3.ObjectUtils
import org.json.JSONArray
import org.json.JSONObject
import org.json.simple.JSONValue
import org.nexial.core.NexialConst.Ws.*
import org.nexial.core.plugins.ws.WebServiceClient
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.model.TmsTestCase
import org.nexial.core.tms.spi.ResponseHandler
import org.nexial.core.tms.spi.TMSOperation
import org.nexial.core.tms.spi.TestcaseOrder
import org.nexial.core.tms.spi.TmsFormatter
import kotlin.system.exitProcess

class AzureDevOpsOperations(
    override var projectId: String, override var client: WebServiceClient,
    override var formatter: TmsFormatter, override var urlPrefix: String
) : TMSOperation {

    override fun createSuite(suiteName: String, testPath: String): JSONObject {
        val suite: MutableMap<String, Any> = mutableMapOf()
        suite["description"] = formatter.formatSuiteDesc(testPath)
        suite["name"] = suiteName
        return ResponseHandler.handleResponse(client.post("${urlPrefix}testplan/plans?$API_VERSION_6_0_PREVIEW_1",
                JSONValue.toJSONString(suite))) as JSONObject
    }

    override fun updateSuite(suiteId: String, testPath: String): JSONObject {
        val suite: MutableMap<String, Any> = mutableMapOf()
        suite["description"] = formatter.formatSuiteDesc(testPath)
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
        return ResponseHandler.handleResponse(
            client.patch("${urlPrefix}testplan/plans/$suiteId?$API_VERSION_6_0_PREVIEW_1",
                JSONValue.toJSONString(suite))) as JSONObject
    }

    override fun addSection(sectionName: String, suiteId: String): JSONObject {
        val response = ResponseHandler.handleResponse(client.get("${urlPrefix}testplan/plans/$suiteId/suites?" +
                        API_VERSION_6_0_PREVIEW_1, "")) as JSONObject
        return (response["value"] as JSONArray)[0] as JSONObject
    }

    override fun addCases(sectionId: String, testCases: List<TmsTestCase>): Map<String, String> {
        val testCaseToScenario = mutableMapOf<String, String>()
        testCases.forEach { testCaseToScenario.putAll(updateCase(sectionId, it, true)) }
        return testCaseToScenario
    }

    override fun updateCase(id: String, testCase: TmsTestCase, isNewTestCase: Boolean): Map<String, String> {
        val testCaseToScenario = mutableMapOf<String, String>()
        val response: JSONObject?
        val scenarioName = testCase.testCaseName
        val testSteps = getTestSteps(scenarioName, testCase)
        if (CollectionUtils.isEmpty(testSteps)) return HashMap()
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE3)
        if (isNewTestCase) {
            response = ResponseHandler.handleResponse(
                client.post("${urlPrefix}wit/workitems/\$Test%20Case?$API_VERSION_6_0",
                    JSONValue.toJSONString(testSteps))) as JSONObject
            //  attach work item to suite
            val id1 = response[ID].toString().toInt()
            client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
            val response1 = ResponseHandler.handleResponse(
                client.post("${urlPrefix}testplan/plans/${id.toInt() - 1}" +
                        "/suites/$id/TestCase?$API_VERSION_6_0_PREVIEW_2",
                    JSONValue.toJSONString(createWorkItemObj(id1)))) as JSONObject
            println(if (response1.has(ID)) "Updating test case: ${response1[ID]}" else "Unable to add testcase $scenarioName")

        } else {
            try {
                println("Updating test case: $id")
                response = ResponseHandler.handleResponse(
                    client.patch("${urlPrefix}wit/workitems/$id?$API_VERSION_6_0",
                        JSONValue.toJSONString(testSteps))) as JSONObject
                // setting back for other api call
                client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
            } catch (e: Exception) {
                System.err.println("Could not update test case '$scenarioName'")
                exitProcess(-1)
            }
            if (ObjectUtils.isEmpty(response)) {
                System.err.println("Could not update test case: $scenarioName")
                exitProcess(-1)
            }
        }

        testCaseToScenario[scenarioName] = response[ID]?.toString()!!
        return testCaseToScenario
    }

    override fun updateCaseOrder(suiteId: String, sectionId: String?, order: List<TestcaseOrder>) {
        try {
            ResponseHandler.handleResponse(client.patch("${urlPrefix}testplan/suiteentry/${suiteId.toInt() + 1}" +
                    "?$API_VERSION_6_0_PREVIEW_1", JSONValue.toJSONString(order)))
            println("Testcase order updated for suite id: $suiteId")
        } catch (e: Exception) {
            println("Unable to update testcase order due to ${e.message}")
        }
    }

    override fun delete(suiteId: String, testcaseId: String): Boolean {
        var isDeleted = false
        try {
            println("Deleting test case: $testcaseId")
            val response = ResponseHandler.handleResponse(client.delete("${urlPrefix}test/TestCases/" +
                    "$testcaseId?$API_VERSION_5_0_PREVIEW", "")) as JSONObject
            if(response.has("error")) {
                println("Unable to delete testcase with id: $testcaseId")
            } else {
                println("Deleted testcase with id: $testcaseId")
                isDeleted = true
            }
        } catch (e: Exception) {
            println("Unable to delete testcase with id '$testcaseId' due to ${e.message}")
        }
        return isDeleted
    }

    override fun getSuiteURL(createSuiteResponse: JSONObject) =
        ((createSuiteResponse["_links"] as JSONObject)["_self"] as JSONObject)["href"].toString()

    override fun getSections(suiteId: String): JSONArray {
        val response = ResponseHandler.handleResponse(
            client.get("${urlPrefix}testplan/plans/${suiteId}/suites?" + API_VERSION_6_0_PREVIEW_1, "")) as JSONObject
        return response["value"] as JSONArray
    }

    override fun getExistingRuns(suiteId: String): JSONArray {
        println("Not supported get existing test runs for AzureDevops.")
        return JSONArray()
    }

    override fun closeRun(id: String) {
        println("NOT Supported to close test run by AzureDevops")
    }

    override fun getExistingActiveRuns(suiteId: String): JSONArray {
        println("NOT Supported to get existing active runs by AzureDevops")
        return JSONArray()
    }

    private fun getTestSteps(scenarioName: String, testCase: TmsTestCase): MutableList<Map<String, Any>> {
        val testSteps = testCase.testSteps
        val stepData = getCustomTestSteps(AZURE_STEPS, formatter.formatTestSteps(testSteps) as String)
        val caseTitle = getCustomTestSteps(AZURE_STEP_TITLE, scenarioName)
        val testDesc = getCustomTestSteps(AZURE_STEP_DESC, testCase.description)
        return mutableListOf(stepData, caseTitle, testDesc)
    }

    private fun getCustomTestSteps(path: String, value: String) =
        mutableMapOf(Pair("path", path), Pair("op", "add"), Pair("value", value))

    private fun createWorkItemObj(testId: Int): MutableList<Map<String, Any>> {
        val workItem1 = mapOf(Pair("id", testId))
        val workItem = mapOf(Pair("workItem", workItem1))
        return mutableListOf(workItem) as MutableList<Map<String, Any>>
    }
}