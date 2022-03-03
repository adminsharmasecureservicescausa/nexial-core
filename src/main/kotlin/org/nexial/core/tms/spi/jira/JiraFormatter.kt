package org.nexial.core.tms.spi.jira

import org.apache.commons.collections4.CollectionUtils
import org.apache.commons.lang3.EnumUtils
import org.apache.commons.lang3.StringUtils
import org.apache.commons.lang3.SystemUtils.USER_NAME
import org.nexial.commons.utils.RegexUtils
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

class JiraFormatter : TmsFormatter {
    override fun formatTestSteps(tmsTestSteps: List<TmsTestStep>): String {
        if(CollectionUtils.isEmpty(tmsTestSteps)) return ""
        val builder = StringBuilder()
        builder.append("h3. ${tmsTestSteps[0].testCase.description}\n\n----\n")
        tmsTestSteps.forEach { step ->
            builder.append("*${step.name}*\n")
            step.tmsCustomSteps.forEach {
                if(StringUtils.isBlank(it.description)) return@forEach
                builder.append("{color:#888291}" +
                        "[ROW ${StringUtils.leftPad((it.rowIndex + 1).toString(), 3, "0")}]$COLOR_END_TEXT " +
                               " ${formatTestStepDescription(it.description)}\n")
            }
            builder.append("$JIRA_COMMENT_COLOR${step.messageId}$COLOR_END_TEXT" + "\n\n")
        }

        return builder.toString()
    }

    override fun formatSuiteDesc(testPath: String): String {
        val project = File(StringUtils.substringBefore(testPath, DEF_REL_LOC_ARTIFACT)).name
        return "Test suite corresponds to ::\n" +
               "|*Project*| $project|\n" +
               "|*File Name*| ${File(testPath).name}|\n" +
               "|*User*| $USER_NAME|\n" +
               "|*Nexial Version*| $NEXIAL_MANIFEST|\n" +
               "|*Modified Time*| ${Date()}|\n"
    }

    override fun formatTestStepDescription(description: String): String {
        val firstWord = description.split(" ".toRegex()).toTypedArray()[0]
        var step1 = description

        if (RegexUtils.match(step1, COMMENT_REGEX, true)) {
            step1 = "${JIRA_COMMENT_COLOR}_${step1}_$COLOR_END_TEXT"
        } else if (TmsImporter.formatBddKeywords &&
            EnumUtils.isValidEnum(BDDKeywords::class.java, StringUtils.upperCase(firstWord))) {
            // bold BDD keywords
            step1 = step1.replaceFirst(firstWord, "*$firstWord*")
            if (AND.keyword == StringUtils.upperCase(firstWord)) step1 = "  $step1"
        } else {
            step1 = "  $step1"
        }

        step1 = RegexUtils.replaceMultiLines(step1, DATA_VAR_REGEX, "\$1{{\$2}}\$3")
        return step1
    }
}