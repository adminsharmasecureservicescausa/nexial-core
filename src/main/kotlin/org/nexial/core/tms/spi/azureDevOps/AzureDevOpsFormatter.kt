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

package org.nexial.core.tms.spi.azureDevOps

import org.apache.commons.collections4.CollectionUtils
import org.apache.commons.lang3.StringUtils
import org.jsoup.Jsoup
import org.nexial.commons.utils.ResourceUtils
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.model.TmsTestStep
import org.nexial.core.tms.spi.TmsFormatter

class AzureDevOpsFormatter : TmsFormatter {
    override fun formatTestSteps(tmsTestSteps: List<TmsTestStep>): String {
        // read template file
        val htmlTemplatePath = javaClass.`package`.name.replace(".", "/") + HTML_TEMPLATE
        val htmlTemplate = ResourceUtils.loadResource(htmlTemplatePath)
        val document = Jsoup.parse(htmlTemplate)
        val stepDataRow = document.select(STEP_DATA)
        val stepData = stepDataRow.outerHtml()
        stepDataRow.before(TABLE_ROWS)
        stepDataRow.forEach { it.remove() }

        val html = document.body().html().replace("\n", "")
        var allTestData = ""
        val prefix = "<step type='ValidateStep'><parameterizedString isformatted='true'><![CDATA["
        val suffix = "]]></parameterizedString><parameterizedString isformatted='true'>" +
                     "</parameterizedString><description/></step>"

        tmsTestSteps.forEach { testStep ->
            if(CollectionUtils.isEmpty(testStep.tmsCustomSteps)) return@forEach
            val activityData = prefix + html.replace(ACTIVITY_NAME, testStep.name, false) + suffix
            var rows = ""

            testStep.tmsCustomSteps.forEach {
                if(StringUtils.isBlank(it.description)) return@forEach
                val rows1 = stepData.replace(TABLE_ROWS, "").replace(ROW_NUM, "${it.rowIndex + 1}")
                rows += rows1.replace(DESC, formatTestStepDescription(it.description))
            }
            allTestData += activityData.replace(TABLE_ROWS, rows).replace(FOOTER, testStep.messageId)
        }
        return "<steps id='0'>${allTestData}</steps>"
    }
}