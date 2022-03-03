package org.nexial.core.tms.tools

import org.apache.commons.cli.DefaultParser
import org.apache.commons.cli.Options
import org.apache.commons.cli.ParseException
import org.apache.commons.lang3.time.StopWatch
import org.nexial.core.tms.TmsConst.*
import org.nexial.core.tms.spi.TmsProcessor
import org.nexial.core.utils.InputFileUtils
import kotlin.system.exitProcess

/**
 * Imports the Nexial Test script or plan file provided as the argument to test rail as a suite,
 * if the file has not been imported before, creates a new Test Suite, otherwise updates the existing one
 */
object TmsImporter {
    var formatBddKeywords = false
    var closePreviousRun = false
    @Throws(ParseException::class)
    @JvmStatic
    fun main(args: Array<String>) {
        val cmd = DefaultParser().parse(initCmdOptions(), args)
        val filepath: String
        var subplan: String? = ""
        if (cmd.hasOption(SCRIPT) && cmd.hasOption(PLAN)) {
            System.err.println("Only one type of test file is allowed per input")
            exitProcess(-1)
        }
        if (cmd.hasOption(SCRIPT)) {
            filepath = cmd.getOptionValue(SCRIPT)
            if (!InputFileUtils.isValidScript(filepath)) {
                System.err.println("Invalid test script - $filepath")
                exitProcess(-1)
            }
        } else if (cmd.hasOption(PLAN) && cmd.hasOption(SUBPLAN)) {
            filepath = cmd.getOptionValue(PLAN)
            subplan = cmd.getOptionValue(SUBPLAN)
            if (!InputFileUtils.isValidPlanFile(filepath)) {
                System.err.println(
                    "specified test plan ($filepath) is not readable or does not contain valid format.")
                exitProcess(-1)
            }
        } else {
            System.err.println(
                "The location of the Nexial script/plan file is required." +
                " In case of Plan file, subplan is required too.")
            exitProcess(-1)
        }
        if (cmd.hasOption(BDD_KEYWORDS)) formatBddKeywords = true
        if (cmd.hasOption(CLOSE_RUN)) closePreviousRun = true
        val watch = StopWatch()
        watch.start()
        TmsProcessor().importToTms(filepath, subplan)
        watch.stop()
        println("Total time:: ${watch.time}")
    }

    /**
     * Command line options
     */
    private fun initCmdOptions(): Options {
        val cmdOptions = Options()
        cmdOptions.addOption(SCRIPT, true,
                             "[REQUIRED] if -" + PLAN + " is missing] The fully qualified " +
                             "path of the test script.")
        cmdOptions.addOption(PLAN, true,
                             ("[REQUIRED if -" + SCRIPT + " is missing] The fully qualified path of a " +
                              "test plan."))
        cmdOptions.addOption(SUBPLAN, true,
                             "[REQUIRED] if -" + PLAN + "is present.The name of the test plan")
        cmdOptions.addOption("b", BDD_KEYWORDS, false,
                             "[OPTIONAL] format step description if starting with BDDKeywords")
        cmdOptions.addOption("c", CLOSE_RUN, false,
                             "[OPTIONAL] Close previous test runs for the respective test suite")
        return cmdOptions
    }
}