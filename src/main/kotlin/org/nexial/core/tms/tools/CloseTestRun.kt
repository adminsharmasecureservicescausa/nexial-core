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

package org.nexial.core.tms.tools

import org.apache.commons.cli.DefaultParser
import org.apache.commons.cli.ParseException
import org.apache.commons.collections4.CollectionUtils
import org.json.JSONObject
import org.nexial.core.tms.TmsConst.ID
import org.nexial.core.tms.TmsConst.NAME
import org.nexial.core.tms.spi.TMSOperation
import org.nexial.core.tms.spi.TmsFactory
import org.nexial.core.tms.spi.TmsMetaJson
import org.nexial.core.tms.spi.testrail.TestRailOperations
import org.nexial.core.tms.tools.TmsImporter.addCmdOptions
import org.nexial.core.tms.tools.TmsImporter.getArgs
import org.nexial.core.utils.ConsoleUtils
import kotlin.system.exitProcess

/**
 * Closes all test runs for the suite associated with the Nexial test file passed in as the argument
 */
class CloseTestRun {
    /**
     * Close any active test runs associated with the provided suite id
     *
     * @param suiteId the suite id associated with the passed in file
     * @param projectId the project id of the current project
     */
    fun closeActiveRuns(suiteId: String?, projectId: String?) {
        val tms = TmsFactory().getTmsInstance(projectId!!)
        val activeRunIds = getActiveTestRuns(suiteId, tms)
        activeRunIds.forEach { tms.closeRun(it) }
    }

    /**
     * Retrieve the ids of the active test runs associated with the provided suite id.
     *
     * @param suiteId the suite id associated with the passed in file
     * @param testRail object of [TestRailOperations] class containing the API client
     * @return List of ids of active test runs for the current suite
     */
    private fun getActiveTestRuns(suiteId: String?, testRail: TMSOperation?): List<String> {
        val activeRunIds: MutableList<String> = ArrayList()
        val activeRuns = testRail!!.getExistingActiveRuns(suiteId!!)
        if (CollectionUtils.size(activeRuns) == 0) {
            ConsoleUtils.error("No active test runs found")
            exitProcess(-1)
        }
        ConsoleUtils.log("Active test runs found")
        for (activeRun: Any in activeRuns!!) {
            if (activeRun is JSONObject) {
                ConsoleUtils.log(
                    "Test Run name: " + activeRun[NAME] + "\tTest Run id: " +
                    activeRun[ID])
                activeRunIds.add(activeRun[ID].toString())
            }
        }
        return activeRunIds
    }

    companion object {
        @Throws(ParseException::class)
        @JvmStatic
        fun main(args: Array<String>) {
            val cmd = DefaultParser().parse(addCmdOptions(), args)
            val cmdArgs = getArgs(cmd)
            val filepath: String = cmdArgs.first
            val subplan = cmdArgs.second

            // retrieve the project.tms meta file
            val tmsTestFile = TmsMetaJson.getJsonEntryForFile(filepath, subplan)
            val file = tmsTestFile.file
            val suiteId = file!!.suiteId
            val closeTestRun = CloseTestRun()
            closeTestRun.closeActiveRuns(suiteId, tmsTestFile.projectId)
        }
    }
}