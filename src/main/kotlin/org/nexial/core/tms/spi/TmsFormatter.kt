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

import org.apache.commons.lang3.EnumUtils
import org.apache.commons.lang3.StringUtils
import org.apache.commons.lang3.SystemUtils
import org.apache.commons.lang3.SystemUtils.USER_NAME
import org.nexial.commons.utils.RegexUtils
import org.nexial.core.NexialConst.Project
import org.nexial.core.NexialConst.Project.DEF_REL_LOC_ARTIFACT
import org.nexial.core.tms.TmsConst
import org.nexial.core.tms.TmsConst.COMMENT_COLOR
import org.nexial.core.tms.TmsConst.COMMENT_REGEX
import org.nexial.core.tms.model.BDDKeywords
import org.nexial.core.tms.model.BDDKeywords.AND
import org.nexial.core.tms.model.TmsTestStep
import org.nexial.core.tms.tools.TmsImporter
import org.nexial.core.utils.ExecUtils
import org.nexial.core.utils.ExecUtils.NEXIAL_MANIFEST
import java.io.File
import java.util.*

interface TmsFormatter {
    /**
     * Returns formatted text/object depending on TMS tools from tmsTestSteps [TmsTestStep] by formatting
     * BDDKeywords if [TmsImporter.formatBddKeywords] is true to update testcase.
     *
     * @param tmsTestSteps [List] of [TmsTestStep] to format
     * @return formatted [Any] object of testcase to update testcases
     */
    fun formatTestSteps(tmsTestSteps: List<TmsTestStep>): Any

    /**
     * Returns suite description well formatted to be updated on the provided TMS tool.
     * This description includes project name, script/plan name, username, nexial version and modification time
     *
     * @param testPath [String] file path of script/plan to be updated in the suite
     * @return formatted [String] of suite description
     */    fun formatSuiteDesc(testPath: String): String {
        val project = File(StringUtils.substringBefore(testPath, DEF_REL_LOC_ARTIFACT)).name
        return """Test suite corresponds to :<br/>
            <table><tr><td><b>Project</b></td><td> = $project</td></tr>
            <tr><td><b>File Name</b></td><td>= ${File(testPath).name}</td></tr>
            <tr><td><b>User</b></td><td>= $USER_NAME</td></tr>
            <tr><td><b>Nexial Version</b></td><td>= $NEXIAL_MANIFEST</td></tr>
            <tr><td><b>Modified Time</b></td><td>= ${Date()}</td></tr></table>
        """.trimMargin()
    }

    /**
     * Returns test step description well formatted with BDDKeywords.
     * Test step description is formatted with BDDKeywords if [TmsImporter.formatBddKeywords] is true
     *
     * @param stepDescription [String] description of the test step from script file
     * @return [String] formatted test step description
     */
    fun formatTestStepDescription(stepDescription: String): String {
        if (!TmsImporter.formatBddKeywords) return stepDescription
        val firstWord = stepDescription.split(" ".toRegex()).toTypedArray()[0]
        var step1 = stepDescription

        if (RegexUtils.match(step1, COMMENT_REGEX, true)) {
            step1 = "<div style='padding-left:10px'><code style='color:$COMMENT_COLOR;'><i>$step1</i></code></div>"
        } else if (EnumUtils.isValidEnum(BDDKeywords::class.java, firstWord.uppercase())) {
            // bold BDD keywords
            step1 = step1.replaceFirst(firstWord, "<b>$firstWord</b>")
            if (AND.keyword == firstWord.uppercase()) step1 = "<div style='padding-left:10px'>$step1</div>"
        } else {
            step1 = "<div style='padding-left:10px'>$step1</div>"
        }

        step1 = RegexUtils.replaceMultiLines(step1, TmsConst.DATA_VAR_REGEX,
                                             "\$1<code style='background-color: #f9ebeb;'><i>\$2</i></code>\$3")
        return step1.replace("\n", "<br/>")
    }
}