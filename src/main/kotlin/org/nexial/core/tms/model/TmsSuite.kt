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
