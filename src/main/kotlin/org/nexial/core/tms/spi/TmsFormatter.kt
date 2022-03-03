package org.nexial.core.tms.spi

import org.apache.commons.lang3.EnumUtils
import org.apache.commons.lang3.StringUtils
import org.apache.commons.lang3.SystemUtils
import org.nexial.commons.utils.RegexUtils
import org.nexial.core.NexialConst.Project
import org.nexial.core.tms.TmsConst
import org.nexial.core.tms.TmsConst.COMMENT_COLOR
import org.nexial.core.tms.TmsConst.COMMENT_REGEX
import org.nexial.core.tms.model.BDDKeywords
import org.nexial.core.tms.model.BDDKeywords.AND
import org.nexial.core.tms.model.TmsTestStep
import org.nexial.core.tms.tools.TmsImporter
import org.nexial.core.utils.ExecUtils
import java.io.File
import java.util.*

interface TmsFormatter {
    fun formatTestSteps(tmsTestSteps: List<TmsTestStep>): Any

    fun formatSuiteDesc(testPath: String): String {
        val project = File(StringUtils.substringBefore(testPath, Project.DEF_REL_LOC_ARTIFACT)).name
        return """Test suite corresponds to :<br/>
            <table><tr><td><b>Project</b></td><td> = $project</td></tr>
            <tr><td><b>File Name</b></td><td>= ${File(testPath).name}</td></tr>
            <tr><td><b>User</b></td><td>= ${SystemUtils.USER_NAME}</td></tr>
            <tr><td><b>Nexial Version</b></td><td>= ${ExecUtils.NEXIAL_MANIFEST}</td></tr>
            <tr><td><b>Modified Time</b></td><td>= ${Date()}</td></tr></table>
        """.trimMargin()
    }
    fun formatTestStepDescription(stepDescription: String): String {
        if (!TmsImporter.formatBddKeywords) return stepDescription
        val firstWord = stepDescription.split(" ".toRegex()).toTypedArray()[0]
        var step1 = stepDescription

        if (RegexUtils.match(step1, COMMENT_REGEX, true)) {
            step1 = "<div style='padding-left:10px'><code style='color:$COMMENT_COLOR;'><i>$step1</i></code></div>"
        } else if (EnumUtils.isValidEnum(BDDKeywords::class.java, firstWord.toUpperCase())) {
            // bold BDD keywords
            step1 = step1.replaceFirst(firstWord, "<b>$firstWord</b>")
            if (AND.keyword == firstWord.toUpperCase()) step1 = "<div style='padding-left:10px'>$step1</div>"
        } else {
            step1 = "<div style='padding-left:10px'>$step1</div>"
        }

        step1 = RegexUtils.replaceMultiLines(step1, TmsConst.DATA_VAR_REGEX,
                                             "\$1<code style='background-color: #f9ebeb;'><i>\$2</i></code>\$3")
        return step1.replace("\n", "<br/>")
    }
}