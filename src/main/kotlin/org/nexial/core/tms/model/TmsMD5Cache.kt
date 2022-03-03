package org.nexial.core.tms.model

import com.coremedia.iso.Hex
import org.nexial.core.tms.tools.TmsImporter
import java.security.MessageDigest

/**
 * Enum to store the various keywords used in BDD
 */
object TmsMD5Cache {
    private val md5 = MessageDigest.getInstance("MD5")

    fun generateMD5(testCase: TmsTestCase): String {
        var tmsData = testCase.description
        testCase.testSteps.forEach { testStep ->
            tmsData += "//${testStep.name}"
            testStep.tmsCustomSteps.forEach { tmsData += "//${it.description}" }
        }
        tmsData += "//${TmsImporter.formatBddKeywords}"

        // applying md5
        md5.reset()
        md5.update(tmsData.toByteArray())
        return Hex.encodeHex(md5.digest())
    }
}