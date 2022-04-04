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

import org.apache.commons.cli.CommandLine
import org.apache.commons.cli.DefaultParser
import org.apache.commons.cli.Options
import org.apache.commons.cli.ParseException
import org.apache.commons.lang3.StringUtils
import org.apache.commons.lang3.time.StopWatch
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.spi.TmsProcessor
import org.nexial.core.utils.ConsoleUtils
import org.nexial.core.utils.InputFileUtils
import kotlin.system.exitProcess

/**
 * Imports the Nexial Test script or plan file as a suite to provided TMS tool e.g. Testrail, AzureDevOps.
 * If the script file or plan file is imported for the first time, this will create a new test suite, otherwise
 * update the existing test suite of the provided TMS tool.
 * Usage:-
 * 1. Test script import:- nexial-tms-importer.cmd -script "scriptPathToImport"
 * 2. Test plan import:- nexial-tms-importer.cmd -plan "planPathToImport" -subplan "subplanFromGivenPlan"
 */
object TmsImporter {
    var formatBddKeywords = false
    var closePreviousRun = false

    @Throws(ParseException::class)
    @JvmStatic
    fun main(args: Array<String>) {
        val cmd = DefaultParser().parse(initCmdOptions(), args)
        val arguments = getArgs(cmd)
        val filepath: String = arguments.first
        val subplan = arguments.second

        if (cmd.hasOption(BDD_KEYWORDS)) formatBddKeywords = true
        if (cmd.hasOption(CLOSE_RUN)) closePreviousRun = true
        val watch = StopWatch()
        watch.start()
        TmsProcessor().importToTms(filepath, subplan)
        watch.stop()
        ConsoleUtils.log("Total time taken to update/upload suite:: ${watch.time/1000} secs")
    }

    fun addCmdOptions(): Options {
        val cmdOptions = Options()
        cmdOptions.addOption(SCRIPT, true,
            "[REQUIRED] if -$PLAN is missing] The fully qualified path of the test script.")
        cmdOptions.addOption(PLAN, true, "[REQUIRED if -$SCRIPT is missing] The fully qualified path of a test plan.")
        cmdOptions.addOption(SUBPLAN, true, "[REQUIRED] if -" + PLAN + "is present.The name of the test plan")
        return cmdOptions
    }

    @JvmStatic
    fun getArgs(cmd: CommandLine): Pair<String, String> {
        val filepath: String
        var subplan = StringUtils.EMPTY

        if (cmd.hasOption(SCRIPT) && cmd.hasOption(PLAN)) {
            ConsoleUtils.error("Only one type of test file is allowed per input.")
            exitProcess(-1)
        }
        if (cmd.hasOption(SCRIPT)) {
            filepath = cmd.getOptionValue(SCRIPT)
            if (!InputFileUtils.isValidScript(filepath)) {
                ConsoleUtils.error("Invalid test script - $filepath")
                exitProcess(-1)
            }
        } else if (cmd.hasOption(PLAN) && cmd.hasOption(SUBPLAN)) {
            filepath = cmd.getOptionValue(PLAN)
            subplan = cmd.getOptionValue(SUBPLAN)
            if (!InputFileUtils.isValidPlanFile(filepath)) {
                ConsoleUtils.error("specified test plan ($filepath) is not readable or does not contain valid format.")
                exitProcess(-1)
            }
        } else {
            ConsoleUtils.error(
                "The option '-plan' or '-script' is required for the Nexial script/plan import. " +
                        "In case of Plan file import, subplan option is required too.")
            exitProcess(-1)
        }
        return Pair(filepath, subplan)
    }

    /**
     * Init Command line options for tms import command
     */
    private fun initCmdOptions(): Options {
        val cmdOptions = addCmdOptions()
        cmdOptions.addOption(
            "b", BDD_KEYWORDS, false,
            "[OPTIONAL] Format step description if starting with BDDKeywords")
        cmdOptions.addOption(
            "c", CLOSE_RUN, false,
            "[OPTIONAL] Close previous test runs for the respective test suite")
        return cmdOptions
    }
}