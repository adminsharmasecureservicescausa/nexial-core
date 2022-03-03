package org.nexial.core.tms.model

import org.apache.commons.lang3.SystemUtils.USER_HOME
import org.nexial.core.utils.ExecUtils.NEXIAL_MANIFEST
import java.util.*

/**
 * Represents a TMS Test Suite, contains the name, id and the url of the test suite as well as the test cases present inside it
 */
class TmsSuite(val name: String, val id: String, val testCases: Map<String, String>, var suiteUrl: String?) {
    constructor(name: String, id: String, testCases: Map<String, String>) : this(name, id, testCases, null)
}

/**
 * Represents a TMS Test Suite, contains the name, id and the url of the test suite as well as the test cases present inside it
 */
class TmsSuiteDesc(val project: String, val fileName: String, val user: String, var nexialVer: String, var date: Date) {
    constructor(project: String, fileName: String) : this(project, fileName, USER_HOME, NEXIAL_MANIFEST, Date())
    override fun toString(): String {
        return "Project = $project\n" +
               "File name = $fileName\n" +
               "User = $user\n" +
               "Nexial Version = $nexialVer\n" +
               "Modification Time = $date\n"
    }
}
