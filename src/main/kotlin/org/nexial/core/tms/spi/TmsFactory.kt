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
import org.nexial.core.NexialConst.Doc.DOCUMENTATION_URL
import org.nexial.core.NexialConst.Project.DEF_REL_PROJ_META_JSON
import org.nexial.core.NexialConst.TMSSettings.*
import org.nexial.core.plugins.ws.WebServiceClient
import org.nexial.core.tms.TmsConst.CLASSPATH_NEXIAL_INIT_XML
import org.nexial.core.tms.spi.TmsSource.*
import org.nexial.core.tms.spi.azureDevOps.AzureDevOpsFormatter
import org.nexial.core.tms.spi.azureDevOps.AzureDevOpsOperations
import org.nexial.core.tms.spi.jira.JiraFormatter
import org.nexial.core.tms.spi.jira.JiraOperations
import org.nexial.core.tms.spi.testrail.TestRailFormatter
import org.nexial.core.tms.spi.testrail.TestRailOperations
import org.nexial.core.utils.ConsoleUtils
import org.springframework.context.support.ClassPathXmlApplicationContext
import java.util.*
import kotlin.system.exitProcess

/**
 * Create TMSOperation instance from setup.jar configuration
 */
class TmsFactory {
    fun getTmsInstance(projectId: String): TMSOperation {
        if (StringUtils.isEmpty(projectId)) {
            ConsoleUtils.error("ProjectId is not defined in $DEF_REL_PROJ_META_JSON; Please do check configuration " +
                    "from documentation " + DOCUMENTATION_URL + "/userguide/TmsManagement")
            exitProcess(-1)
        }

        val data = loadTmsData()
        val encoded = String(Base64.getEncoder().encode("${data.user ?: ""}:${data.password}".toByteArray()))
        val client = WebServiceClient(null).withBasicAuth(encoded)
        val basicURL = StringUtils.appendIfMissing(data.url, "/")
        return when (val source1 = data.source.lowercase()) {
            TEST_RAIL.source ->
                TestRailOperations(projectId, client, TestRailFormatter(), "${basicURL}index.php?/api/v2/")
            AZURE.source ->
                AzureDevOpsOperations(projectId, client, AzureDevOpsFormatter(), "$basicURL$projectId/_apis/")
            JIRA.source  -> JiraOperations(projectId, client, JiraFormatter(), "${basicURL}rest/api/2/")
            else         -> {
                ConsoleUtils.error("Invalid TMS source $source1; Please do check \"$TMS_SOURCE\" property " +
                                   "from documentation " + DOCUMENTATION_URL + "/userguide/TmsManagement")
                exitProcess(-1)
            }
        }
    }

    private fun loadTmsData(): TMSAccessData {
        ClassPathXmlApplicationContext(CLASSPATH_NEXIAL_INIT_XML)
        val source = System.getProperty(TMS_SOURCE)
        val username = System.getProperty(TMS_USERNAME)
        val password = System.getProperty(TMS_PASSWORD)
        val url = System.getProperty(TMS_URL)
        if (StringUtils.isAnyEmpty(source, url)) {
            ConsoleUtils.error("TMS source and URL can not empty; Please do check configuration for TMS " +
                               "from documentation " + DOCUMENTATION_URL + "/userguide/TmsManagement")
            exitProcess(-1)
        }
        return TMSAccessData(source, username, password, url)
    }
}
