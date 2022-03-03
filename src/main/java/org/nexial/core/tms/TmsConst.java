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

package org.nexial.core.tms;

import java.io.File;
import java.text.SimpleDateFormat;

import static org.nexial.core.NexialConst.STD_DATE_FORMAT;

/**
 * Test Management System related constants
 */
public class TmsConst {
    public static SimpleDateFormat df = new SimpleDateFormat(STD_DATE_FORMAT);

    public static final String SCRIPT = "script";
    public static final String PLAN = "plan";
    public static final String OUTPUT = "output";
    public static final String CLASSPATH_NEXIAL_INIT_XML = "classpath:/nexial-init.xml";
    public static final String ROW = "Row";

    public static final String NAT = "(nat)";
    public static final String DESCRIPTION = "description";
    public static final String SUBPLAN = "subplan";
    public static final String SCENARIO = "scenario";
    public static final String BDD_KEYWORDS = "bddKeywords";
    public static final String CLOSE_RUN = "closeRun";

    // TestRail Constants
    public static final String DESCRIPTION1 = "Description";
    public static final String EXPECTED = "expected";
    public static final String NBSP = "&nbsp;";
    public static final String ID = "id";
    public static final String KEY = "key";
    public static final String CASE_IDS = "case_ids";
    public static final String RUN = "run";
    public static final String NAME = "name";
    public static final String TITLE = "title";
    public static final String TEMPLATE_ID = "template_id";
    public static final String CUSTOM_PRECONDS = "custom_preconds";
    public static final String CUSTOM_STEPS_SEPARATED = "custom_steps_separated";
    public static final String SUITE_ID = "suite_id";

    // BDD  formatting related constants
    public static final String COMMENT_REGEX = "^\\s*\\(.+\\)\\s*$";
    public static final String DATA_VAR_REGEX = "(.*?)(\\$\\{.+?\\})(.*?)";
    public static final String COMMENT_COLOR = "#9c9797";

    // Azure Template const
    public static final String HTML_TEMPLATE = "/AzureHtmlTemplate.html";
    public static final String ACTIVITY_NAME = "{{ACTIVITY_NAME}}";
    public static final String ROW_NUM = "{{ROW_NUM}}";
    public static final String FOOTER = "{{FOOTER}}";
    public static final String TABLE_ROWS = "{{TABLE_ROWS}}";
    public static final String DESC = "{{DESC}}";
    public static final String ID1 = "{{id}}";
    public static final String STEP_DATA = "tr.stepData";
    public static final String AZURE_STEPS = "/fields/Microsoft.VSTS.TCM.Steps";
    public static final String AZURE_STEP_TITLE = "/fields/System.Title";
    public static final String AZURE_STEP_DESC = "/fields/System.Description";
    public static final String API_VERSION_6_0_PREVIEW_1 = "api-version=6.0-preview.1";
    public static final String API_VERSION_6_0_PREVIEW_2 = "api-version=6.0-preview.2";
    public static final String API_VERSION_6_0 = "api-version=6.0";
    public static final String API_VERSION_5_0_PREVIEW = "api-version=5.0-preview.1";

    // JIRA CONSTANTS
    public static final String JIRA = "jira";
    public static final String EPIC = "Epic";
    public static final String STORY = "Story";
    public static final String SUBTASK = "Subtask";

    public static final String LATEST_FROM = "latestFrom";
    public static final String EXECUTION_SUMMARY = "execution-detail.json";
    public static final String REGEX_PATTERN = "^\\d{8}_\\d{6}$";
    public static final String OUTPUT_EXCEL_PATTERN = "^(.*)\\.\\d{8}_\\d{6}\\.\\d{3,}\\.xlsx$";
    public static final String RESULT_LINK_TEXT = "[Click here to see complete Execution Result|";
    public static final String FOCUSSED_COMMENT_ID = "?focusedCommentId=";
    public static final String COLOR1 = "{color:#6554c0}";
    public static final String PASSED_COLOR = "{color:#2C5F2D}";
    public static final String FAILED_COLOR = "{color:#ff0000}";
    public static final String JIRA_COMMENT_COLOR = "{color:" + COMMENT_COLOR + "}";
    public static final String COLOR_END_TEXT = "{color}";
    public static final String EXECUTION_OUTPUT_HTML = File.separator + "execution-output.html";

}
