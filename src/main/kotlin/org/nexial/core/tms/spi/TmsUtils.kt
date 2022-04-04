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

import org.apache.commons.lang3.StringUtils
import org.json.JSONArray
import org.json.JSONObject
import org.nexial.core.plugins.ws.Response
import org.nexial.core.utils.ConsoleUtils
import kotlin.system.exitProcess

/**
 * Enum to store the various keywords used in BDD
 */
enum class TmsSource(val source: String) {
    AZURE("azure"),
    TEST_RAIL("testrail"),
    JIRA("jira");
}

data class TMSAccessData(val source: String, val user: String?, val password: String, val url: String)

data class TestcaseOrder(val id: String, val testName: String, val sequenceNumber: Int, val suiteEntryType: String) {
    override fun toString() = "{\"id\": $id , \"testName\" : \"$testName\", " +
            "\"sequenceNumber\": $sequenceNumber, \"suiteEntryType\":\"$suiteEntryType\"}"
}

class ResponseHandler {
    companion object {
        fun handleResponse(response: Response?): Any {
            val result: Any = if (response != null) {
                val responseBody = response.body
                if (StringUtils.isBlank(responseBody)) JSONObject() else {
                    if (responseBody.startsWith("{"))
                        JSONObject(responseBody)
                    else if(responseBody.startsWith("[")) JSONArray(responseBody)
                    else {
                        ConsoleUtils.error("Internal server error with status code ${response.returnCode};")
                        exitProcess(-1)
                    }
                }
            } else {
                JSONObject()
            }
            val statusCode = response!!.returnCode

            if (statusCode != 200 && statusCode != 201 && statusCode != 204) {
                var error = "No additional error message received"
                if (result is JSONObject) {
                    error = if (result.has("error")) {
                        '"'.toString() + result["error"] as String + '"'
                    } else {
                        response.body
                    }
                }
                ConsoleUtils.error("Operation failed with status code '$statusCode' with $error.")
                exitProcess(-1)
            }
            return result
        }
    }
}
