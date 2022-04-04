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

package org.nexial.core.tms.spi.testrail

import org.apache.commons.lang3.EnumUtils
import org.apache.commons.lang3.StringUtils
import org.apache.commons.lang3.SystemUtils.USER_NAME
import org.nexial.core.NexialConst.Project.DEF_REL_LOC_ARTIFACT
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.model.BDDKeywords
import org.nexial.core.tms.model.BDDKeywords.AND
import org.nexial.core.tms.model.TmsTestStep
import org.nexial.core.tms.spi.TmsFormatter
import org.nexial.core.tms.tools.TmsImporter
import org.nexial.core.utils.ExecUtils.NEXIAL_MANIFEST
import java.io.File
import java.util.*
import kotlin.collections.set

class TestRailFormatter : TmsFormatter {

    /**
     * Returns a {@link List} of the test steps along with the custom separated steps.
     *
     * @param tmsTestSteps a {@link List} of test steps for a Test Case. Represented by activities in Nexial
     * @return a {@link List} of {@link Map} containing the test steps and their custom steps
     */
    override fun formatTestSteps(tmsTestSteps: List<TmsTestStep>): MutableList<Map<String, String>> {
        val stepsSeparated = mutableListOf<Map<String, String>>()

        tmsTestSteps.forEach { step ->
            val testStep = mutableMapOf<String, String>()
            testStep["content"] = step.name
            val builder = StringBuilder()
            builder.append("||| $ROW").append("|").append(DESCRIPTION1).append("\n")
            var isEmpty = true
            step.tmsCustomSteps.forEach {
                if (!StringUtils.isBlank(it.description)) isEmpty = false else return@forEach
                builder.append("||").append(it.rowIndex + 1).append("|")
                builder.append(formatTestStepDescription(it.description)).append("\n")
            }

            if (isEmpty) return@forEach
            testStep[EXPECTED] = builder.append(step.messageId).toString()
            stepsSeparated.add(testStep)
        }
        return stepsSeparated
    }

    override fun formatSuiteDesc(testPath: String): String {
        val project = File(StringUtils.substringBefore(testPath, DEF_REL_LOC_ARTIFACT)).name
        return "Test suite corresponds to :: \n" +
               "||Project|$project\n" +
               "||File|${File(testPath).name}\n" +
               "||User|$USER_NAME\n" +
               "||Nexial Version|$NEXIAL_MANIFEST\n" +
               "||Modified Time|${Date()}"
    }

    /**
     * Format the custom step description on the basis of the [BDDKeywords]
     *
     * @param stepDescription a single custom test step
     * @return a formatted custom step
     */
    override fun formatTestStepDescription(stepDescription: String): String {
        if (!TmsImporter.formatBddKeywords) return stepDescription
        val stepWords = stepDescription.split(" ".toRegex()).toTypedArray()
        if (stepWords.isEmpty()) return stepDescription
        val firstWord = stepWords[0]
        if (AND.keyword == firstWord || !EnumUtils.isValidEnum(BDDKeywords::class.java,
                                                               firstWord)) return " $stepDescription"
        return stepDescription
    }
}