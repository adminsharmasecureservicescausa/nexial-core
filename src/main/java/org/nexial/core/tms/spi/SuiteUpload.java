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

package org.nexial.core.tms.spi;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;
import org.nexial.core.tms.model.TmsSuite;
import org.nexial.core.tms.model.TmsTestCase;
import org.nexial.core.utils.ConsoleUtils;

import static org.nexial.core.tms.TmsConst.ID;

/**
 * Create a new suite (fresh import) for the nexial test file passed in as an argument.
 */
public class SuiteUpload {

    private final Map<Integer, Map<String, String>> testCaseToStep = new HashMap<>();
    private final String suiteName;
    private final String testPath;
    private final TMSOperation tms;

    public SuiteUpload(String suiteName, String testPath, TMSOperation tms) {
//        tms = new TmsFactory().getTmsInstance(projectId);
        this.tms = tms;
        this.suiteName = suiteName;
        this.testPath = testPath;
    }

    public Map<Integer, Map<String, String>> getTestCaseToStep() { return testCaseToStep; }

    /**
     * Create a new suite for the Nexial script file passed in as an argument.
     *
     * @param testCases List of valid {@link TmsTestCase} instances for each scenario inside the script
     * @return TmsSuite object containing details of the newly created suite
     */
    protected TmsSuite uploadScript(List<TmsTestCase> testCases) {
        JSONObject createSuiteResponse = tms.createSuite(suiteName, testPath);
        String suiteId = createSuiteResponse.get(ID).toString();
        ConsoleUtils.log("Test suite created with id: " + suiteId);
        JSONObject addSectionResponse = tms.addSection(suiteName, suiteId);
        Map<String, String> testCaseToScenario = tms.addCases(addSectionResponse.get(ID).toString(), testCases);
        return new TmsSuite(suiteName, suiteId, testCaseToScenario, tms.getSuiteURL(createSuiteResponse));
    }

    /**
     * Create a new suite for the plan file passed in
     *
     * @param testCasesToPlanStep {@link Map} of {@link TmsTestCase} instance representing the scenarios
     *        specified in each plan step
     * @return {@link TmsSuite} object containing details of the newly created suite
     */
    protected TmsSuite uploadPlan(LinkedHashMap<Integer, List<TmsTestCase>> testCasesToPlanStep) {
        try {
            JSONObject createSuiteResponse = tms.createSuite(suiteName, testPath);
            String suiteId = createSuiteResponse.get(ID).toString();
            JSONObject addSectionResponse = tms.addSection(suiteName, suiteId);

            Map<String, String> newTestCaseResponse = new HashMap<>();
            testCasesToPlanStep.forEach((row, testCases) -> {
                Map<String, String> caseToScenario = tms.addCases(addSectionResponse.get(ID).toString(), testCases);
                newTestCaseResponse.putAll(caseToScenario);
                testCaseToStep.put(row, caseToScenario);
            });

            return new TmsSuite(suiteName, suiteId, newTestCaseResponse, tms.getSuiteURL(createSuiteResponse));
        } catch (Exception e) {
            ConsoleUtils.error("Unable to upload complete suite due to " + e.getMessage());
            System.exit(-1);
        }
        return null;
    }
}
