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

package org.nexial.core.tms.model

import com.coremedia.iso.Hex
import org.nexial.core.tms.tools.TmsImporter
import java.security.MessageDigest

object TmsMD5Cache {
    private const val CACHE_VALUE_SEPARATOR = "@#*&$#"
    private val md5 = MessageDigest.getInstance("MD5")

    /**
     * Returns cached [String] of MD5 hashed [TmsTestCase] containing scenario description, activity name and
     * activity description separated steps and BDDKeyword.
     *
     * @param testCase [TmsTestCase] of the suite. Represented by scenarios in Nexial
     * @return cached [String] of [TmsTestCase] using MD5 hashing
     */
    fun generateMD5(testCase: TmsTestCase): String {
        var tmsData = testCase.description
        testCase.testSteps.forEach { testStep ->
            tmsData += "$CACHE_VALUE_SEPARATOR${testStep.name}"
            testStep.tmsCustomSteps.forEach { tmsData += "$CACHE_VALUE_SEPARATOR${it.description}" }
        }
        tmsData += "$CACHE_VALUE_SEPARATOR${TmsImporter.formatBddKeywords}"

        // applying md5
        md5.reset()
        md5.update(tmsData.toByteArray())
        return Hex.encodeHex(md5.digest())
    }
}