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

package org.nexial.core.tms.spi.jira

import org.apache.commons.io.FileUtils
import org.apache.commons.lang3.StringUtils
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
import org.nexial.core.utils.ConsoleUtils
import org.nexial.core.utils.JSONPath
import java.io.File
import java.util.*
import kotlin.system.exitProcess

class JiraOperations(override var projectId: String, override var client: WebServiceClient,
                     override var formatter: TmsFormatter, override var url: String) : TMSOperation {

    private var suiteIssueTypeId: String? = null
    private var caseIssueTypeId: String? = null
    private var accountId: String? = null

    /** set suite issue type for suite and testcases from TMS_SUITE_ISSUE_TYPE and TMS_CASE_ISSUE_TYPE */
    fun setSuiteIssueType() {
        if (!StringUtils.isAnyEmpty(suiteIssueTypeId, caseIssueTypeId)) return

        val suiteType = System.getProperty(TMS_SUITE_ISSUE_TYPE, STORY)
        val caseType = System.getProperty(TMS_CASE_ISSUE_TYPE, SUBTASK)

        val projectInfo = ResponseHandler.handleResponse(client.get("${url}project/$projectId", "")) as JSONObject
        if (!projectInfo.has(ID)) {
            ConsoleUtils.error("Unable to retrieve project id of th  $projectId")
            exitProcess(-1)
        }
        val suiteIssueInfo = retrieveIssueInfo(suiteType, projectInfo[ID] as String)
        val caseIssueInfo = retrieveIssueInfo(caseType, projectInfo[ID] as String)
        if ((suiteIssueInfo["hierarchyLevel"] as Double) != (caseIssueInfo["hierarchyLevel"] as Double + 1)) {
            ConsoleUtils.error("Please do check hierarchy level for issue types under JIRA settings. " +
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
            client.post("${url}issue", JSONValue.toJSONString(payload))) as JSONObject
    }

    override fun updateSuite(suiteId: String, testPath: String): JSONObject {
        val issueData = IssueData(Fields(description = formatter.formatSuiteDesc(testPath)))
        val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
        return ResponseHandler.handleResponse(
            client.put("${url}issue/$suiteId", JSONValue.toJSONString(payload))) as JSONObject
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
            ConsoleUtils.log("Adding test case '$scenarioName'")
            val issueData = IssueData(Fields(summary = scenarioName, issuetype = Id(id = caseIssueTypeId),
                                             project = Id(key = projectId), parent = Id(id = id),
                                             assignee = Id(id = retrieveAccountId()),
                                             description = "${formatter.formatTestSteps(testCase.testSteps)}"))
            val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
            response = ResponseHandler.handleResponse(
                client.post("${url}issue", JSONValue.toJSONString(payload))) as JSONObject
            responseId = response[ID] as String
            ConsoleUtils.log("Added test case '$scenarioName' with id $responseId")
        } else {
            try {
                ConsoleUtils.log("Updating test case '$scenarioName'")
                val issueData = IssueData(Fields(summary = scenarioName,
                                                 description = "${formatter.formatTestSteps(testCase.testSteps)}"))
                val payload = GSON.fromJson(GSON.toJson(issueData), MutableMap::class.java)
                ResponseHandler.handleResponse(client.put("${url}issue/$id",
                                                                     JSONValue.toJSONString(payload))) as JSONObject
                responseId = id
                ConsoleUtils.log("Updated test case '$scenarioName' with id: $id.")
            } catch (e: Exception) {
                ConsoleUtils.error("Could not update test case '$scenarioName' due to ${e.message}")
                exitProcess(-1)
            }
        }

        testCaseToScenario[scenarioName] = responseId
        return testCaseToScenario
    }

    override fun delete(suiteId: String, testcaseId: String): Boolean {
        var isDeleted = false
        try {
            ConsoleUtils.log("Deleting test case: $testcaseId")
            val response = ResponseHandler.handleResponse(client.delete("${url}issue/$testcaseId", "")) as JSONObject
            if(response.has("error")) {
                ConsoleUtils.error("Unable to delete testcase with id: $testcaseId")
            } else {
                ConsoleUtils.log("Deleted testcase with id: $testcaseId")
                isDeleted = true
            }
        } catch (e: Exception) {
            ConsoleUtils.error("Unable to delete testcase with id '$testcaseId' due to ${e.message}")
        }
        return isDeleted
    }

    override fun updateCaseOrder(suiteId: String, sectionId: String?, order: List<TestcaseOrder>) {
        ConsoleUtils.error("Reordering is not supported for JIRA.")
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
        ConsoleUtils.error("NOT supported get existing test runs for JIRA.")
        return null
    }

    override fun closeRun(id: String) = ConsoleUtils.error("NOT Supported to close test run by JIRA")

    override fun getExistingActiveRuns(suiteId: String): JSONArray? {
        ConsoleUtils.error("NOT Supported to get existing active runs for JIRA")
        return null
    }

    /** Add execution results to mentioned issue as a comment
     *
     * @param issueId id of the issue
     * @param body  result body to upload in the issue comment
     * @return [JSONObject] of the response after uploadig result
     */
    private fun addResult(issueId: String, body: String): JSONObject {
        client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE)
        return ResponseHandler.handleResponse(client.post("${url}issue/$issueId/comment",
                                                          JSONValue.toJSONString(
                                                              mutableMapOf(Pair("body", body))))) as JSONObject
    }

    /** Upload execution output files
     *
     * @param files [MutableList] of execution files to be uploaded
     * @param issueId id of the issue to which files to be uploaded
     */
    private fun uploadFiles(files: MutableList<String>, issueId: String) {
        // 1. attach file
        client.addHeader(WS_CONTENT_TYPE, WS_IGMORE_CONTENT_TYPE)
        client.addHeader("X-Atlassian-Token", "no-check")
        files.forEach {
            ResponseHandler.handleResponse(client.postMultipart("${url}issue/$issueId/attachments",
               "file=$it", "file"))
        }
    }

    /** Upload execution files and create and return execution report information
     *
     * @param issueId id of the issue to which execution output to be uploaded
     * @param summary [ExecutionSummary] from which result data to be uploaded
     */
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

    /** Get common body prefix for the execution result
     *
     * @param summary [ExecutionSummary] of the exection output to be uploaded
     * @return basic execution result e.g. Start time, elapsed time
     *
     */
    private fun getBodyPrefix(summary: ExecutionSummary): String {
        val startTime = df.format(Date(summary.startTime))
        val elapsedTime = DateUtility.formatStopWatchTime(summary.elapsedTime)
        return "|${COLOR1}Execution Result$COLOR_END_TEXT$NL*${summary.name}*" +
                "|${COLOR1}Started On$COLOR_END_TEXT$NL*$startTime*" +
                "|${COLOR1}Execution Time$COLOR_END_TEXT$NL*$elapsedTime*$NL"
    }

    /** Retrieve supported JIRA issue types information for provided project
     *
     * @param typeName name of the issue type e.g. Epic, Task, Subtask
     * @param projectId id of the project to retrieve issue type information from
     * @return [Map] of issue type information
     */
    private fun retrieveIssueInfo(typeName: String, projectId: String): Map<*, *> {
        val jsonArray = ResponseHandler.handleResponse(client.get("${url}issuetype", ""))
        val issueTypesResponse = JSONPath.find(jsonArray as JSONArray, "[name=$typeName]")
        if (issueTypesResponse != null) {
            if (issueTypesResponse.startsWith("{") && issueTypesResponse.endsWith("}")) {
                val issueTypeData = GSON.fromJson(issueTypesResponse, MutableMap::class.java) as MutableMap<String, Any>
                if (getValidIssueInfo(issueTypeData, projectId)) return issueTypeData

            } else if (issueTypesResponse.startsWith("[") && issueTypesResponse.endsWith("]")) {
                val issueTypesList = GSON.fromJson(issueTypesResponse, MutableList::class.java)
                for (i in 0 until issueTypesList.size) {
                    val issueTypeData = issueTypesList[i] as MutableMap<String, Any>
                    if (getValidIssueInfo(issueTypeData, projectId)) return issueTypeData
                }
            }
        }
        ConsoleUtils.error("Provided issue type $typeName not supported for your JIRA.")
        val json1 = JSONPath.find(jsonArray, "name => distinct")
        ConsoleUtils.error("Supported JIRA issue types list:: $json1")
        exitProcess(-1)
    }

    /** Check if given jira issue type is valid for given project
     *
     * @param map [MutableMap] of the issueType information
     * @param expectedProjectId [String] expected project id to validate available project id from issue type information
     * @return [Boolean] if issue type is valid for expected project id
     */
    private fun getValidIssueInfo(map: MutableMap<String, Any>, expectedProjectId: String): Boolean {
        if (map.containsKey("scope")) {
            val scope = map["scope"] as Map<*, *>
            val project = scope["project"] as Map<*, *>
            val projectId = project["id"] as String
            if (projectId == expectedProjectId) return true
        }
        return false
    }

    /** Retrieve account id of the user importing Nexial script/plan to assign issue
     *
     * @return account id of the user
     */
    private fun retrieveAccountId(): String? {
        if (accountId != null) return accountId
        val jsonArray = ResponseHandler.handleResponse(client.get("${url}users/search", "")) as JSONArray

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

/** POJO to create issue/suite. */
data class Fields(val summary: String? = null, val description: String? = null, val issuetype: Id? = null,
                  val project: Id? = null, val parent: Id? = null, val assignee: Id? = null)

/** POJO to create issue id object. */
data class Id(val id: String? = null, val key: String? = null)

/** POJO to create issue data object. */
data class IssueData(val fields: Fields?)
