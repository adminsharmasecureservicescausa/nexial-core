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

package org.nexial.core.tms.spi

import org.json.JSONObject
import org.json.JSONArray
import org.nexial.core.model.ExecutionSummary
import org.nexial.core.plugins.ws.WebServiceClient
import org.nexial.core.tms.model.TmsTestCase
import org.nexial.core.utils.ConsoleUtils

interface TMSOperation {
    var projectId: String
    var client: WebServiceClient
    var formatter: TmsFormatter
    var url: String

    /**
     * Create a new test suite with the provided suite name
     *
     * @param suiteName the name of suite
     * @return the json response of the API after suite creation
     */
    fun createSuite(suiteName: String, testPath: String): JSONObject

    /**
     * Update test suite with the provided runtime config like description, Nexial Version and modified time
     *
     * @param suiteId the name of suite
     * @return the json response of the API after suite updating
     */
    fun updateSuite(suiteId: String, testPath: String): JSONObject

    /**
     * Add section (mainly for TestRail and for others suite create response)
     *
     * @param sectionName the name of section
     * @param suiteId suite id
     * @return the json response of the API after adding section
     */
    fun addSection(sectionName: String, suiteId: String): JSONObject

    /**
     * Add test cases (mainly for TestRail and for others suite create response)
     *
     * @param sectionId the id of section
     * @param testCases List of the TmsTestcase
     * @return the map of the added testcase name to testId
     */
    fun addCases(sectionId: String, testCases: List<TmsTestCase>): Map<String, String>

    /**
     * Add test cases (mainly for TestRail and for others suite create response)
     *
     * @param id testcase id to update
     * @param testCase TmsTestcase to update
     * @param isNewTestCase to check if is new testcase
     * @return the map of the added testcase name to testId
     */
    fun updateCase(id: String, testCase: TmsTestCase, isNewTestCase: Boolean): Map<String, String>

    /**
     * Delete test case
     *
     * @param suiteId the id of section
     * @param testcaseId id of testcase to delete
     * @return pass is testcase deleted else false
     */
    fun delete(suiteId: String, testcaseId: String) : Boolean

    /**
     * Reorder test cases
     *
     * @param suiteId the id of section
     * @param sectionId id of section if any otherwise suiteId only
     * @param order list of TestCaseOrder
     */
    fun updateCaseOrder(suiteId: String, sectionId: String?, order: List<TestcaseOrder>)

    /**
     * Retrieve suite url from suite response
     * @param createSuiteResponse response while creating to
     * @return suite url
     */
    fun getSuiteURL(createSuiteResponse: JSONObject): String

    /**
     * Retrieve sections if required
     *
     * @param suiteId the id of section
     * @return array of sections if any else empty array
     */
    fun getSections(suiteId: String): JSONArray?

    /**
     * Retrieve existing active runs in case of TestRails
     *
     * @param suiteId the id of section
     * @return array of active runs if any else empty array
     */
    fun getExistingActiveRuns(suiteId: String): JSONArray?

    /**
     * Retrieve existing runs in case of TestRails
     *
     * @param suiteId the id of section
     * @return array of all existing runs if any else empty array
     */
    fun getExistingRuns(suiteId: String): JSONArray?

    /**
     * Close test runs      *
     * @param id of the test run
     */
    fun closeRun(id: String)

    /**
     * Add test results for testcases
     * @param summary executionSummary to add results from
     * @param suiteId the id of section
     * @param scenarioIds list of scenarioIds to update
     * @param suiteUrl url of the suite
     */
    fun addResults(summary: ExecutionSummary, suiteId: String, scenarioIds: MutableList<String>, suiteUrl: String) {
        ConsoleUtils.error("Only supported for JIRA TMS tool till now.")
    }
}