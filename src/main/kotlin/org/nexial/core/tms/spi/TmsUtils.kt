package org.nexial.core.tms.spi

import org.apache.commons.lang3.StringUtils
import org.json.JSONArray
import org.json.JSONObject
import org.nexial.core.plugins.ws.Response

/**
 * Enum to store the various keywords used in BDD
 */
enum class TmsSource(val source: String) {
    AZURE("azure"),
    TEST_RAIL("testrail"),
    JIRA("jira");
}

data class TMSAccessData(val source: String, val user: String?, val password: String, val url: String)

data class TestcaseOrder(val id: String, val testName: String, val sequenceNumber: Int, val suiteEntryType:String) {
    override fun toString() = "{\"id\": $id , \"testName\" : \"$testName\", " +
            "\"sequenceNumber\": $sequenceNumber, \"suiteEntryType\":\"$suiteEntryType\"}"
}

class ResponseHandler {
    companion object {
        fun handleResponse(response: Response?): Any {
            val result : Any = if (response != null) {
                val responseBody = response.body
                if (StringUtils.isBlank(responseBody)) JSONObject() else {
                    if (responseBody.startsWith("{")) JSONObject(responseBody) else JSONArray(responseBody)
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
                throw Exception("API returned HTTP $statusCode with ($error)")
            }
            return result
        }
    }
}
