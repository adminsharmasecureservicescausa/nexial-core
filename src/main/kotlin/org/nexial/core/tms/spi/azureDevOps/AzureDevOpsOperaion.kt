/*
 * Copyright 2012-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * 	http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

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
import org.nexial.core.utils.ConsoleUtils
import kotlin.system.exitProcess

/**
 * Perform all the AzureDevOps related operations
 */
class AzureDevOpsOperations(
    override var projectId: String, override var client: WebServiceClient,
    override var formatter: TmsFormatter, override var url: String) : TMSOperation {

    override fun createSuite(suiteName: String, testPath: String): JSONObject {
        val suite: MutableMap<String, Any> = mutableMapOf()
        suite[DESCRIPTION] = formatter.formatSuiteDesc(testPath)
        suite[NAME] = suiteName
        return ResponseHandler.handleResponse(client.post("${url}testplan/plans?$API_VERSION_6_0_PREVIEW_1",
                JSONValue.toJSONString(suite))) as JSONObject
    }

    override fun updateSuite(suiteId: String, testPath: String): JSONObject {
        val suite: MutableMap<String, Any> = mutableMapOf()
        suite[DESCRIPTION] = formatter.formatSuiteDesc(testPath)
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
        return ResponseHandler.handleResponse(
            client.patch("${url}testplan/plans/$suiteId?$API_VERSION_6_0_PREVIEW_1",
                JSONValue.toJSONString(suite))) as JSONObject
    }

    override fun addSection(sectionName: String, suiteId: String): JSONObject {
        val response = ResponseHandler.handleResponse(client.get("${url}testplan/plans/$suiteId/suites?" +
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
        val testSteps = getTestSteps(testCase)
        if (CollectionUtils.isEmpty(testSteps)) return HashMap()
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE3)
        if (isNewTestCase) {
            response = ResponseHandler.handleResponse(
                client.post("${url}wit/workitems/\$Test%20Case?$API_VERSION_6_0",
                    JSONValue.toJSONString(testSteps))) as JSONObject
            //  attach work item to suite
            val caseId = response[ID].toString().toInt()
            client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
            ConsoleUtils.log("Adding test case '$scenarioName'")
            val response1 = ResponseHandler.handleResponse(
                client.post("${url}testplan/plans/${id.toInt() - 1}" +
                        "/suites/$id/TestCase?$API_VERSION_6_0_PREVIEW_2",
                    JSONValue.toJSONString(createWorkItemObj(caseId)))) as JSONObject
            if (response1.has("count") && (response1["count"] as Int) > 0)
                ConsoleUtils.log("Added test case '$scenarioName' with $caseId")
            else ConsoleUtils.log("Could not add testcase '$scenarioName'")
        } else {
            try {
                ConsoleUtils.log("Updating test case $scenarioName")
                response = ResponseHandler.handleResponse(
                    client.patch("${url}wit/workitems/$id?$API_VERSION_6_0",
                        JSONValue.toJSONString(testSteps))) as JSONObject
                ConsoleUtils.log("Updated test case $scenarioName with id $id")
                // setting back for other api call
                client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
                if (ObjectUtils.isEmpty(response)) {
                    ConsoleUtils.error("Could not update test case '$scenarioName'")
                    exitProcess(-1)
                }
            } catch (e: Exception) {
                ConsoleUtils.error("Could not update test case '$scenarioName'")
                exitProcess(-1)
            }
        }

        testCaseToScenario[scenarioName] = response[ID]?.toString()!!
        return testCaseToScenario
    }

    override fun updateCaseOrder(suiteId: String, sectionId: String?, order: List<TestcaseOrder>) {
        try {
            ResponseHandler.handleResponse(client.patch("${url}testplan/suiteentry/${suiteId.toInt() + 1}" +
                    "?$API_VERSION_6_0_PREVIEW_1", JSONValue.toJSONString(order)))
            ConsoleUtils.log("Updated testcase order")
        } catch (e: Exception) {
            ConsoleUtils.error("Could not update testcase order due to ${e.message}")
        }
    }

    override fun delete(suiteId: String, testcaseId: String): Boolean {
        var isDeleted = false
        try {
            ConsoleUtils.log("Deleting test case with id $testcaseId")
            val response = ResponseHandler.handleResponse(client.delete("${url}test/TestCases/" +
                    "$testcaseId?$API_VERSION_5_0_PREVIEW", "")) as JSONObject
            if(response.has("error")) {
                ConsoleUtils.error("Could not delete testcase with id: $testcaseId")
            } else {
                ConsoleUtils.log("Deleted testcase with id $testcaseId")
                isDeleted = true
            }
        } catch (e: Exception) {
            ConsoleUtils.error("Could not delete testcase with id '$testcaseId' due to ${e.message}")
        }
        return isDeleted
    }

    override fun getSuiteURL(createSuiteResponse: JSONObject) =
        ((createSuiteResponse["_links"] as JSONObject)["_self"] as JSONObject)["href"].toString()

    override fun getSections(suiteId: String): JSONArray {
        val response = ResponseHandler.handleResponse(
            client.get("${url}testplan/plans/${suiteId}/suites?" + API_VERSION_6_0_PREVIEW_1, "")) as JSONObject
        return response["value"] as JSONArray
    }

    override fun getExistingRuns(suiteId: String): JSONArray {
        ConsoleUtils.error("Not supported retrieving existing test runs for AzureDevops. Continuing....")
        return JSONArray()
    }

    override fun closeRun(id: String) = ConsoleUtils.error("NOT Supported to close test run by AzureDevops")

    override fun getExistingActiveRuns(suiteId: String): JSONArray {
        ConsoleUtils.error("NOT Supported retrieving existing active runs by AzureDevops. Continuing....")
        return JSONArray()
    }

    /**
     * Returns test steps in the format as per AzureDevOps from [TmsTestCase].
     *
     * @param testCase [TmsTestCase] to retrieve test steps in required format
     * @return [MutableList] of required Map data format of test steps
     */
    private fun getTestSteps(testCase: TmsTestCase): MutableList<Map<String, Any>> {
        val testSteps = testCase.testSteps
        val stepData = getCustomTestSteps(AZURE_STEPS, formatter.formatTestSteps(testSteps) as String)
        val caseTitle = getCustomTestSteps(AZURE_STEP_TITLE, testCase.testCaseName)
        val testDesc = getCustomTestSteps(AZURE_STEP_DESC, testCase.description)
        return mutableListOf(stepData, caseTitle, testDesc)
    }

    /**
     * Returns customTestSteps in the format needed to create testcase description.
     * This format is provided by AzureDevOps to create testcases with description
     *
     * @param path mentioned by AzureDevOps e.g [AZURE_STEPS], [AZURE_STEP_DESC], [AZURE_STEP_TITLE]
     * @param value value for above path
     * @return [MutableMap] of customTestSteps format
     */
    private fun getCustomTestSteps(path: String, value: String) =
        mutableMapOf(Pair("path", path), Pair("op", "add"), Pair("value", value))

    /**
     * Returns work item list object created with testId
     *
     * @param testId of work item to be created
     * @return [MutableList] of WorkItem object
     */
    private fun createWorkItemObj(testId: Int) =
        mutableListOf(mapOf(Pair("workItem", mapOf(Pair("id", testId))))) as MutableList<Map<String, Any>>

}

