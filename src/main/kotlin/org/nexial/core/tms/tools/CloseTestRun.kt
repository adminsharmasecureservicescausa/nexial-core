package org.nexial.core.tms.tools

import org.apache.commons.cli.DefaultParser
import org.apache.commons.cli.Options
import org.apache.commons.cli.ParseException
import org.apache.commons.collections4.CollectionUtils
import org.apache.commons.lang3.StringUtils
import org.json.JSONObject
import org.nexial.core.tms.TmsConst
import org.nexial.core.tms.spi.TMSOperation
import org.nexial.core.tms.spi.TmsFactory
import org.nexial.core.tms.spi.TmsMetaJson
import org.nexial.core.tms.spi.testrail.TestRailOperations
import org.nexial.core.utils.InputFileUtils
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
        val tms = TmsFactory().getTmsInstance(
            projectId!!)
        val activeRunIds = getActiveTestRuns(suiteId, tms)
        for (activeRun: String? in activeRunIds) {
            tms!!.closeRun(activeRun!!)
        }
    }

    /**
     * Retrieve the ids of the active test runs associated with the provided suite id
     *
     * @param suiteId the suite id associated with the passed in file
     * @param testRail object of [TestRailOperations] class containing the API client
     * @return List of ids of active test runs for the current suite
     */
    private fun getActiveTestRuns(suiteId: String?, testRail: TMSOperation?): List<String> {
        val activeRunIds: MutableList<String> = ArrayList()
        val activeRuns = testRail!!.getExistingActiveRuns(suiteId!!)
        if (CollectionUtils.size(activeRuns) == 0) {
            println("No active test runs found")
            exitProcess(-1)
        }
        println("Active runs found: ")
        for (activeRun: Any in activeRuns!!) {
            if (activeRun is JSONObject) {
                println(
                    "Test Run name: " + activeRun[TmsConst.NAME] + "\tTest Run id: " +
                    activeRun[TmsConst.ID])
                activeRunIds.add(activeRun[TmsConst.ID].toString())
            }
        }
        return activeRunIds
    }

    companion object {
        @Throws(ParseException::class)
        @JvmStatic
        fun main(args: Array<String>) {
            val cmd = DefaultParser().parse(initCmdOptions(), args)
            var filepath = ""
            var subplan = ""
            if (cmd.hasOption(TmsConst.SCRIPT) && cmd.hasOption(TmsConst.PLAN)) {
                println("Only one type of test file is allowed per input")
                exitProcess(-1)
            }
            if (cmd.hasOption(TmsConst.SCRIPT)) {
                filepath = cmd.getOptionValue(TmsConst.SCRIPT)
                if (InputFileUtils.isValidScript(filepath)) {
                    println("Invalid test script - $filepath")
                    exitProcess(-1)
                }
            } else if (cmd.hasOption(TmsConst.PLAN) && cmd.hasOption(TmsConst.SUBPLAN)) {
                filepath = cmd.getOptionValue(TmsConst.PLAN)
                subplan = cmd.getOptionValue(TmsConst.SUBPLAN)
                if (!InputFileUtils.isValidPlanFile(filepath)) {
                    println(
                        "specified test plan ($filepath) is not readable or does not contain valid format.")
                }
            } else {
                println("The location of the Nexial script/plan file is required. " +
                        "In case of Plan file, subplan is required")
                exitProcess(-1)
            }
            if (StringUtils.isNotEmpty(subplan)) {
                println("Input Plan test file: $filepath and Subplan Name :$subplan")
            } else {
                println("Input Script test file: $filepath")
            }

            // retrieve the project.tms meta file
            val tmsTestFile = TmsMetaJson.getJsonEntryForFile(filepath, subplan)
            val file = tmsTestFile.file
            val suiteId = file!!.suiteId
            val closeTestRun = CloseTestRun()
            closeTestRun.closeActiveRuns(suiteId, tmsTestFile.projectId)
        }

        /**
         * Command line options
         */
        private fun initCmdOptions(): Options {
            val cmdOptions = Options()
            cmdOptions.addOption(TmsConst.SCRIPT, true,
                                 "[REQUIRED] if -" + TmsConst.PLAN + " is missing] The fully qualified " +
                                 "path of the test script.")
            cmdOptions.addOption(TmsConst.PLAN, true,
                                 "[REQUIRED if -" + TmsConst.SCRIPT + " is missing] The fully qualified path of a " +
                                 "test plan.")
            cmdOptions.addOption(TmsConst.SUBPLAN, true,
                                 "[REQUIRED] if -" + TmsConst.PLAN + "is present.The name of the test plan")
            return cmdOptions
        }
    }
}