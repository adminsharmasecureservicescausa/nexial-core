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

package org.nexial.core.tms.spi.testrail;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.simple.JSONValue;
import org.nexial.commons.utils.TextUtils;
import org.nexial.core.model.ExecutionSummary;
import org.nexial.core.plugins.ws.Response;
import org.nexial.core.plugins.ws.WebServiceClient;
import org.nexial.core.tms.TmsConst;
import org.nexial.core.tms.model.TmsTestCase;
import org.nexial.core.tms.spi.ResponseHandler;
import org.nexial.core.tms.spi.TMSOperation;
import org.nexial.core.tms.spi.TestcaseOrder;
import org.nexial.core.tms.spi.TmsFormatter;

import static org.nexial.core.NexialConst.Ws.WS_CONTENT_TYPE;
import static org.nexial.core.NexialConst.Ws.WS_JSON_CONTENT_TYPE;
import static org.nexial.core.tms.TmsConst.*;

/**
 * Class containing methods relating to various test rail operations
 */
public class TestRailOperations implements TMSOperation {
    private final WebServiceClient client;
    private final String projectId;
    private TmsFormatter formatter;
    private String urlSuffix;

    public TestRailOperations(String projectId, WebServiceClient client,
                              TmsFormatter formatter, String urlSuffix) {
        this.client = client;
        this.projectId = projectId;
        this.formatter = formatter;
        this.urlSuffix = urlSuffix;
    }

    @NotNull
    public String getProjectId() { return projectId; }

    @Override
    public void setProjectId(@NotNull String projectId) { }

    @NotNull
    public WebServiceClient getClient() { return client; }

    @Override
    public void setClient(@NotNull WebServiceClient client) { }

    @NotNull
    @Override
    public TmsFormatter getFormatter() { return formatter; }

    @Override
    public void setFormatter(@NotNull TmsFormatter formatter) { this.formatter = formatter; }

    @NotNull
    public JSONObject createSuite(@NotNull String suiteName, @NotNull String testPath) {
        Map<String, Object> suite = new HashMap<>();
        JSONObject jsonObject = null;
        suite.put(NAME, suiteName);
        suite.put(DESCRIPTION, formatter.formatSuiteDesc(testPath));
        try {
            client.addHeader(WS_CONTENT_TYPE, WS_JSON_CONTENT_TYPE);
            System.out.println("Creating suite for project id: " + projectId + " with name: " + suiteName);
            jsonObject = (JSONObject) ResponseHandler.Companion.handleResponse(
                client.post(urlSuffix + "add_suite/" + projectId, JSONValue.toJSONString(suite)));
        } catch (Exception e) {
            System.err.println("Suite creation failed: " + e.getMessage());
            System.exit(-1);
        }
        return jsonObject;
    }

    @NotNull
    @Override
    public JSONObject updateSuite(@NotNull String suiteId, @NotNull String testPath) {
        Map<String, Object> suite = new HashMap<>();
        JSONObject jsonObject = null;
        suite.put(DESCRIPTION, formatter.formatSuiteDesc(testPath));
        try {
            System.out.println("Updating suite with suite id: " + suiteId);
            jsonObject = (JSONObject) ResponseHandler.Companion.handleResponse(client.post(urlSuffix + "update_suite/" +
                            suiteId, JSONValue.toJSONString(suite)));
        } catch (Exception e) {
            System.err.println("Suite creation failed: " + e.getMessage());
            System.exit(-1);
        }
        return jsonObject;
    }

    /**
     * Create a new section inside the suite associated with the specified suite id
     *
     * @param sectionName the name of the section
     * @param suiteId     the suite id in which we the section is to be added
     * @return the json response of the API after section creation
     */
    @NotNull
    @Override
    public JSONObject addSection(@NotNull String sectionName, @NotNull String suiteId) {
        JSONObject jsonObject = null;
        Map<String, Object> section = new HashMap<>();
        section.put(DESCRIPTION, "Section corresponding to script: " + sectionName);
        section.put(NAME, sectionName);
        section.put(SUITE_ID, suiteId);
        try {
            System.out.println("Creating section for suite: " + sectionName);
            jsonObject = (JSONObject) ResponseHandler.Companion.handleResponse(client.post(urlSuffix + "add_section/" + projectId,
                                                                                           JSONValue.toJSONString(section)));
        } catch (Exception e) {
            System.err.println("Section creation unsuccessful: " + e.getMessage());
            System.exit(-1);
        }
        return jsonObject;
    }

    /**
     * Add new test cases inside the section specified
     *
     * @param sectionId the section id received after section creation
     * @param testCases {@link List} of {@link TmsTestCase} containing test cases and test steps
     * @return a {@link Map} of test case id to the test case name
     */
    @NotNull
    @Override
    public Map<String, String> addCases(@NotNull String sectionId, List<? extends TmsTestCase> testCases) {
        Map<String, String> testCaseIdToTestName = new HashMap<>();
        testCases.forEach(tmsTestCase -> testCaseIdToTestName.putAll(updateCase(sectionId, tmsTestCase, true)));
        return testCaseIdToTestName;
    }

    /**
     * Adds or update a single test case based on the input parameters
     *
     * @param id            in case of new test case, this will represent the section id in which new test case is to be added,
     *                      otherwise it represents the test case id of the test case to update
     * @param tmsTestCase   an instance of {@link TmsTestCase} containing Test Case and Test Steps
     * @param isNewTestCase true if a new test case is to be added, false if an existing test case is to be updated
     * @return a {@link Map} of the test case id to the test case name
     */
    @NotNull
    @Override
    public Map<String, String> updateCase(@NotNull String id, @NotNull TmsTestCase tmsTestCase, boolean isNewTestCase) {
        if (StringUtils.isEmpty(id)) {
            System.err.println("Unable to add or update the test case");
            System.exit(-1);
        }
        Map<String, String> testCaseToTestName = new HashMap<>();
        JSONObject response = null;
        String testCaseName = tmsTestCase.getTestCaseName();
        Map<String, Object> testCase = getTestCase(tmsTestCase, testCaseName);
        if (isNewTestCase) {
            try {
                System.out.println("Adding test case: " + testCase.get(TITLE));
                response = (JSONObject) ResponseHandler.Companion.handleResponse(client.post(urlSuffix +
                                "add_case/" + id, JSONValue.toJSONString(testCase)));
                if (ObjectUtils.isEmpty(response)) {
                    System.err.println("Could not add test case: " + testCase.get(TITLE).toString());
                }
                System.out.println("Testcase created with ID : " + response.get(ID));
            } catch (Exception e) {
                System.err.println(
                    "Could not add test case: " + testCase.get("title") + " : " + e.getMessage());
                System.exit(-1);
            }

        } else {
            try {
                System.out.println("Updating test case: " + testCase.get(TITLE));
                response = (JSONObject) ResponseHandler.Companion.handleResponse(client.post(urlSuffix + "update_case/" + id,
                                                                                             JSONValue.toJSONString(testCase)));
            } catch (Exception e) {
                System.err.println("Could not update test case: " + testCaseName + " : " + e.getMessage());
                System.exit(-1);
            }
            if (ObjectUtils.isEmpty(response)) {
                System.err.println("Could not update test case: " + testCaseName);
                System.exit(-1);
            }
        }
        testCaseToTestName.put(testCaseName, response.get(ID).toString());
        return testCaseToTestName;
    }

    /**
     * Delete the specified test cases from the suite
     *
     * @param suiteId {@link List} sectionId of test cases to delete
     * @param testcaseId      {@link String} test case id to delete
     */
    public boolean delete(@NotNull String suiteId, @NotNull String testcaseId) {
        boolean isDeleted = false;
        try {
            System.out.println("Deleting test case with id: " + testcaseId);
            JSONObject response = (JSONObject) ResponseHandler.Companion.handleResponse(
                    client.post(urlSuffix + "delete_case/" + testcaseId, JSONValue.toJSONString(0)));
            if(response.has("error")) {
                System.err.println("unable to delete test case: " + testcaseId);
            } else {
                isDeleted = true;
                System.out.println("Deleted test case with id: " + testcaseId);
            }
        } catch (Exception e) {
            System.err.println("Could not delete test case: " + testcaseId + " : " + e.getMessage());
        }
        return isDeleted;
    }

    /**
     * Return the existing runs for the suite associated with the specified suite id
     *
     * @param suiteId suite id
     * @return a {@link JSONArray} of all the Test runs associated with the suite
     */
    public JSONArray getExistingRuns(@NotNull String suiteId) {
        JSONArray jsonArray = null;
        try {
            System.out.println("Retrieving existing runs for suiteId: " + suiteId);
            jsonArray = (JSONArray) ResponseHandler.Companion.handleResponse(client.get(urlSuffix + "get_runs/" + projectId + "&suite_id=" + suiteId,
                                                                                        ""));
        } catch (Exception e) {
            System.err.println("Could not retrieve existing runs for suiteId: " + suiteId + ": " + e.getMessage());
            System.exit(-1);
        }
        return jsonArray;
    }

    @NotNull
    @Override
    public String getSuiteURL(JSONObject createSuiteResponse) {
        return createSuiteResponse.get("url").toString();
    }

    /**
     * Return all the Test Cases belonging to the suite associated with the specified suite id
     *
     * @param suiteId the suite id
     * @return a {@link JSONArray} of the test cases inside the suite
     */
    public JSONArray getCasesForSuite(String suiteId) {
        JSONArray jsonArray = null;
        try {
            System.out.println("Retrieving test cases for suiteId: " + suiteId);
            jsonArray = (JSONArray) ResponseHandler.Companion.handleResponse(client.get(urlSuffix + "get_cases/" + projectId +
                                                                                        "&suite_id=" + suiteId, ""));
        } catch (Exception e) {
            System.err.println("Could not retrieve test cases: " + e.getMessage());
            System.exit(-1);
        }
        return jsonArray;
    }

    /**
     * Reorder the Test Cases inside the suite id specified according to their order in the String passed in
     *
     * @param suiteId   the suite id
     * @param sectionId the section id
     * @param order     {@link List<TestcaseOrder>} containing the test case ids in order
     */
    public void updateCaseOrder(@NotNull String suiteId, String sectionId, @NotNull List<TestcaseOrder> order) {
        try {
            if (StringUtils.isEmpty(sectionId)) {
                JSONObject section = (JSONObject) Objects.requireNonNull(getSections(suiteId)).get(0);
                sectionId = section.get(ID).toString();
            }
            Map<String, String> scenarios = new HashMap<>();
            List<String> testIdList = order.stream().map(TestcaseOrder::getId).collect(Collectors.toList());
            String testIdss = TextUtils.toString(testIdList, ",");
            scenarios.put(CASE_IDS, testIdss);
            System.out.println("Re-ordering test cases for suite id: " + suiteId);
            client.post(urlSuffix + "move_cases_to_section/" + sectionId, JSONValue.toJSONString(scenarios));
        } catch (Exception e) {
            System.err.println("Error occurred during re-ordering of test cases: " + e.getMessage());
            System.exit(-1);
        }
    }

    /**
     * Retrieve all the sections associated with the suite id passed in
     *
     * @param suiteId the suite id
     * @return JSONArray containing the sections belonging to the suite
     */
    public JSONArray getSections(@NotNull String suiteId) {
        JSONArray sections = new JSONArray();
        try {
            JSONObject sectionResponse = (JSONObject) ResponseHandler.Companion.handleResponse(
                client.get(urlSuffix + "get_sections/" + projectId + "&suite_id=" + suiteId, ""));
            sections = (JSONArray) sectionResponse.get("sections");
        } catch (Exception e) {
            System.err.println(
                "Unable to retrieve sections for project: " + projectId + "and suite id: " + suiteId + " : " +
                e.getMessage());
            System.exit(-1);
        }
        return sections;
    }

    /**
     * Close the Test Run associated with the Test Run id passed in
     *
     * @param runId test run id
     */
    public void closeRun(@NotNull String runId) {
        try {
            Map<String, String> runMap = new HashMap<>();
            runMap.put(RUN, runId);
            JSONObject run = (JSONObject)  ResponseHandler.Companion.handleResponse(client.post(urlSuffix + "close_run/" + runId,
                                                                                                JSONValue.toJSONString(runMap)));
            System.out.println("Closed test run: " + run.get(TmsConst.ID) + " | " + run.get(NAME));
        } catch (IOException e) {
            System.err.println("Error occurred during closing of active test run:" + runId + ": " + e.getMessage());
            System.exit(-1);
        }
    }

    /**
     * Get all the existing active runs for the suite id passed in
     *
     * @param suiteId the suite id
     * @return a {@link JSONArray} containing the active runs
     */
    public JSONArray getExistingActiveRuns(@NotNull String suiteId) {
        JSONArray activeRuns = new JSONArray();
        try {
            JSONObject activerunsResponse = (JSONObject) ResponseHandler.Companion.handleResponse(client.get(urlSuffix + "get_runs/" + projectId +
                                                                                                             "&suite_id=" +
                                                                                                             suiteId + "&is_completed=0", ""));
            activeRuns = (JSONArray) activerunsResponse.get("runs");
            if (activeRuns.length() == 0) {
                System.out.println("There are no active runs for the specified file. All runs are already closed");
            }
        } catch (IOException e) {
            System.err.println("Could not retrieve active test runs: " + e.getMessage());
            return activeRuns;
        }
        return activeRuns;
    }



    @NotNull
    @Override
    public String getUrlPrefix() {
        return null;
    }

    @Override
    public void setUrlPrefix(@NotNull String urlSuffix) {

    }

    @Override
    public void addResults(@NotNull ExecutionSummary summary,
                           @NotNull String suiteId,
                           @NotNull List<String> scenarioIds,
                           @NotNull String suiteUrl) {
        // TMSOperation.super.addResults(summary, suiteId, scenarioIds, suiteUrl);
    }

    /**
     * Returns a Test Rail Test Case to be sent as an input to the Test Case creation API
     *
     * @param tmsTestCase  {@link TmsTestCase} instance containing the test case name and the test steps
     * @param testCaseName the name of the test case
     * @return a {@link Map} representing the input to the test case creation API
     */
    private Map<String, Object> getTestCase(TmsTestCase tmsTestCase, String testCaseName) {
        List<Map<String, String>> testSteps =
            (List<Map<String, String>>) formatter.formatTestSteps(tmsTestCase.getTestSteps());
        Map<String, Object> testCase = new HashMap<>();
        testCase.put(TITLE, testCaseName);
        testCase.put(TEMPLATE_ID, 2);
        testCase.put(CUSTOM_PRECONDS, "See the Steps section for details");
        if (CollectionUtils.isEmpty(testSteps)) { return testCase; }
        testCase.put(CUSTOM_STEPS_SEPARATED, testSteps);
        return testCase;
    }
}
