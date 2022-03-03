package org.nexial.core.tms.spi.jira

import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
import org.apache.xpath.operations.Bool
import org.json.JSONArray
import org.json.JSONObject
import org.json.simple.JSONValue
import org.nexial.commons.utils.DateUtility
import org.nexial.commons.utils.RegexUtils
import org.nexial.core.NexialConst.*
import org.nexial.core.NexialConst.TMSSettings.*
import org.nexial.core.NexialConst.Ws.*
import org.nexial.core.model.ExecutionSummary
import org.nexial.core.plugins.ws.WebServiceClient
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.model.TmsTestCase
import org.nexial.core.tms.spi.ResponseHandler
import org.nexial.core.tms.spi.TMSOperation
import org.nexial.core.tms.spi.TestcaseOrder
import org.nexial.core.tms.spi.TmsFormatter
import org.nexial.core.utils.JSONPath
import java.io.File
import java.util.*
import kotlin.system.exitProcess

class JiraOperations(override var projectId: String, override var client: WebServiceClient,
                     override var formatter: TmsFormatter, override var urlPrefix: String) : TMSOperation {

    private var suiteIssueTypeId: String? = null
    private var caseIssueTypeId: String? = null
    private var accountId: String? = null

    /** set suite issue type for suite and testcases from TMS_SUITE_ISSUE_TYPE and TMS_CASE_ISSUE_TYPE */
    fun setSuiteIssueType() {
        if (!StringUtils.isAnyEmpty(suiteIssueTypeId, caseIssueTypeId)) return

        val suiteType = System.getProperty(TMS_SUITE_ISSUE_TYPE, STORY)
        val caseType = System.getProperty(TMS_CASE_ISSUE_TYPE, SUBTASK)

        val projectInfo = ResponseHandler.handleResponse(client.get("${urlPrefix}project/$projectId", "")) as JSONObject
        if (!projectInfo.has(ID)) {
            println("Unable to retrieve project id of th  $projectId")
            exitProcess(-1)
        }
        val suiteIssueInfo = retrieveIssueInfo(suiteType, projectInfo[ID] as String)
        val caseIssueInfo = retrieveIssueInfo(caseType, projectInfo[ID] as String)
        if ((suiteIssueInfo["hierarchyLevel"] as Double) != (caseIssueInfo["hierarchyLevel"] as Double + 1)) {
            println("Please do check hierarchy level for issue types under JIRA settings. " +
                    "$suiteType issue does not support child issue of type $caseType.")
            exitProcess(-1)
        }
        suiteIssueTypeId = suiteIssueInfo[ID] as String
        caseIssueTypeId = caseIssueInfo[ID] as String
    }

    override fun createSuite(suiteName: String, testPath: String): JSONObject {
        setSuiteIssueType()
        val fields = Fields(summary = suiteName, issuetype = Id(suiteIssueTypeId), project = Id(key = projectId),
                            description = formatter.formatSuiteDesc(testPath), assignee = Id(retrieveAccountId()))
        val issueData = IssueData(fields)
        val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
        return ResponseHandler.handleResponse(
            client.post("${urlPrefix}issue", JSONValue.toJSONString(payload))) as JSONObject
    }

    override fun updateSuite(suiteId: String, testPath: String): JSONObject {
        val issueData = IssueData(Fields(description = formatter.formatSuiteDesc(testPath)))
        val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
        return ResponseHandler.handleResponse(
            client.put("${urlPrefix}issue/$suiteId", JSONValue.toJSONString(payload))) as JSONObject
    }

    override fun addSection(sectionName: String, suiteId: String) = JSONObject(mutableMapOf(Pair(ID, suiteId),
                                                                                            Pair(NAME, sectionName)))

    override fun addCases(sectionId: String, testCases: List<TmsTestCase>): Map<String, String> {
        val testCaseToScenario = mutableMapOf<String, String>()
        testCases.forEach { testCaseToScenario.putAll(updateCase(sectionId, it, true)) }
        return testCaseToScenario
    }

    override fun updateCase(id: String, testCase: TmsTestCase, isNewTestCase: Boolean): Map<String, String> {
        val testCaseToScenario = mutableMapOf<String, String>()
        val response: JSONObject
        val responseId: String
        val scenarioName = testCase.testCaseName
        setSuiteIssueType()
        if (isNewTestCase) {
            println("Creating test case '$scenarioName' under the suite id: $id")
            val issueData = IssueData(Fields(summary = scenarioName, issuetype = Id(id = caseIssueTypeId),
                                             project = Id(key = projectId), parent = Id(id = id),
                                             assignee = Id(id = retrieveAccountId()),
                                             description = "${formatter.formatTestSteps(testCase.testSteps)}"))
            val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
            response = ResponseHandler.handleResponse(
                client.post("${urlPrefix}issue", JSONValue.toJSONString(payload))) as JSONObject
            responseId = response[ID] as String
            println("Created test case '$scenarioName' with id $responseId")
        } else {
            try {
                println("Updating test case '$scenarioName' with id: $id")
                val issueData = IssueData(Fields(summary = scenarioName,
                                                 description = "${formatter.formatTestSteps(testCase.testSteps)}"))
                val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
                response = ResponseHandler.handleResponse(client.put("${urlPrefix}issue/$id",
                                                                     JSONValue.toJSONString(payload))) as JSONObject
                responseId = id
                println("Test case '$scenarioName' with id: $id is updated")
            } catch (e: Exception) {
                System.err.println("Could not update test case '$scenarioName': ${e.message}")
                exitProcess(-1)
            }
        }

        testCaseToScenario[scenarioName] = responseId
        return testCaseToScenario
    }

    override fun delete(suiteId: String, testcaseId: String): Boolean {
        var isDeleted = false
        try {
            println("Deleting test case: $testcaseId")
            val response = ResponseHandler.handleResponse(client.delete("${urlPrefix}issue/$testcaseId", "")) as JSONObject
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

    override fun updateCaseOrder(suiteId: String, sectionId: String?, order: List<TestcaseOrder>) {
        println("Reordering not supported for JIRA")
        return
    }

    override fun addResults(summary: ExecutionSummary, suiteId: String, scenarioIds: MutableList<String>,
                            suiteUrl: String) {
        val bodyPrefix = getBodyPrefix(summary)
        val suiteCommentBody = bodyPrefix + updateResult(suiteId, summary)
        val suiteResult = addResult(suiteId, suiteCommentBody)
        val testCaseCommentBody = bodyPrefix + NL + RESULT_LINK_TEXT + suiteUrl +
                FOCUSSED_COMMENT_ID + suiteResult.getString("id") + "]"
        scenarioIds.forEach { addResult(it, testCaseCommentBody) }
    }

    override fun getSuiteURL(createSuiteResponse: JSONObject) = System.getProperty(TMS_URL) +
                                                                "browse/${createSuiteResponse[KEY]}"

    override fun getSections(suiteId: String): JSONArray = JSONArray().put(JSONObject(mutableMapOf(Pair(ID, suiteId))))

    override fun getExistingRuns(suiteId: String): JSONArray? {
        println("NOT supported get existing test runs for JIRA.")
        return null
    }

    override fun closeRun(id: String) = println("NOT Supported to close test run by JIRA")

    override fun getExistingActiveRuns(suiteId: String): JSONArray? {
        println("NOT Supported to get existing active runs by JIRA")
        return null
    }

    private fun addResult(issueId: String, body: String): JSONObject {
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
        return ResponseHandler.handleResponse(client.post("${urlPrefix}issue/$issueId/comment",
                                                          JSONValue.toJSONString(
                                                              mutableMapOf(Pair("body", body))))) as JSONObject
    }

    private fun uploadFiles(files: MutableList<String>, issueId: String) {
        // 1. attach file
        client.addHeader(WS_CONTENT_TYPE, WS_IGMORE_CONTENT_TYPE)
        client.addHeader("X-Atlassian-Token", "no-check")
        files.forEach {
            println(ResponseHandler.handleResponse(client.postMultipart("${urlPrefix}issue/$issueId/attachments",
                "file=$it", "file")))
        }
    }

    private fun updateResult(issueId: String, summary: ExecutionSummary): String {
        // 1. attach file
        val excelReports = StringBuilder()
        val files: MutableList<String> = ArrayList()
        FileUtils
            .listFiles(File(System.getProperty(OPT_OUT_DIR)), arrayOf("xlsx"), false).stream()
            .filter { !it.name.startsWith("~") && RegexUtils.match(it.name, OUTPUT_EXCEL_PATTERN) }
            .forEach {
                files.add(it.absolutePath)
                excelReports.append("Click below icon to download output excel *${it.name}*!" +
                        "${it.name}|width=30,height=30!$NL")
            }
        // upload files before adding link
        uploadFiles(files, issueId)
        val htmlReport = System.getProperty(OPT_OUT_DIR) + EXECUTION_OUTPUT_HTML
        var htmlReportInfo = ""
        if (System.getProperty(OPT_OUT_DIR) != null && File(htmlReport).exists()) {
            htmlReportInfo = "Go to below location to view HTML Report" + NL + File(htmlReport).absolutePath + NL
        }
        // 2. add comment
        return "|${PASSED_COLOR}Passed Tests$NL*${summary.passCount}*$COLOR_END_TEXT" +
                "|${FAILED_COLOR}Failed Tests$NL*${summary.failCount}*$COLOR_END_TEXT" +
                "|${COLOR1}Success Rate$COLOR_END_TEXT$NL*${summary.successRateString}*$NL$NL" +
                "|$htmlReportInfo" +
                "|$excelReports"
    }

    private fun getBodyPrefix(summary: ExecutionSummary): String {
        val startTime = df.format(Date(summary.startTime))
        val elapsedTime = DateUtility.formatStopWatchTime(summary.elapsedTime)
        return "|${COLOR1}Execution Result$COLOR_END_TEXT$NL*${summary.name}*" +
                "|${COLOR1}Started On$COLOR_END_TEXT$NL*$startTime*" +
                "|${COLOR1}Execution Time$COLOR_END_TEXT$NL*$elapsedTime*$NL"
    }

    private fun retrieveIssueInfo(typeName: String, projectId: String): Map<*, *> {
        val jsonArray = ResponseHandler.handleResponse(client.get("${urlPrefix}issuetype", ""))
        val issueTypesResponse = JSONPath.find(jsonArray as JSONArray, "[name=$typeName]")
        if (issueTypesResponse != null) {
            if (issueTypesResponse.startsWith("{") && issueTypesResponse.endsWith("}")) {
                val issueTypeData = GSON.fromJson(issueTypesResponse, MutableMap::class.java)
                if (getValidIssueInfo(issueTypeData as MutableMap<String, Any>, projectId)) return issueTypeData

            } else if (issueTypesResponse.startsWith("[") && issueTypesResponse.endsWith("]")) {
                val issueTypesList = GSON.fromJson(issueTypesResponse, MutableList::class.java)
                for (i in 0 until issueTypesList.size) {
                    val issueTypeData = issueTypesList[i] as MutableMap<*, *>
                    if (getValidIssueInfo(issueTypeData as MutableMap<String, Any>, projectId)) return issueTypeData
                }
            }
        }
        println("Provided issue type $typeName not supported for your JIRA.")
        // todo might need to check for particular project
        val json1 = JSONPath.find(jsonArray, "name => distinct")
        println("Supported JIRA issue types list:: $json1")
        exitProcess(-1)
    }

    private fun getValidIssueInfo(map: MutableMap<String, Any>, expectedProjectId: String): Boolean {
        if (map.containsKey("scope")) {
            val scope = map["scope"] as Map<*, *>
            val project = scope["project"] as Map<*, *>
            val projectId = project["id"] as String
            if (projectId == expectedProjectId) return true
        }
        return false
    }

    private fun retrieveAccountId(): String? {
        if (accountId != null) return accountId
        val jsonArray = ResponseHandler.handleResponse(client.get("${urlPrefix}users/search", "")) as JSONArray

        for (i in 0 until jsonArray.length()) {
            val jsonObject = jsonArray[i] as JSONObject
            if (jsonObject["active"] == true &&
                (jsonObject.has("emailAddress") && jsonObject["emailAddress"] == System.getProperty(TMS_USERNAME) ||
                 jsonObject.has("displayName") && jsonObject["displayName"] == System.getProperty(TMS_USERNAME))) {
                accountId = jsonObject["accountId"] as String
                return accountId
            }
        }
        return accountId
    }
}

data class Fields(val summary: String? = null, val description: String? = null, val issuetype: Id? = null,
                  val project: Id? = null, val parent: Id? = null, val assignee: Id? = null)

data class Id(val id: String? = null, val key: String? = null)
data class IssueData(val fields: Fields?)
