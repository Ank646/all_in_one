/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
 * All Rights Reserved.
 *
 * znt Zentren fuer Neue Technologien GmbH ("ZNT")
 * Lena-Christ-Str. 2
 * 82031 Gruenwald
 * GERMANY
 * +49 (89) 6418080
 *
 * This software is furnished under a license and may only be used,
 * copied, modified or distributed in accordance with the terms of such
 * license or as otherwise permitted by ZNT or an authorized third party.
 *
 * ZNT's warranty for the software and liability in connection with this
 * software are limited in accordance with the applicable license terms.
 */

package ui.RetrieveAndRedirectPacOmInstanceUrl

import com.vaadin.flow.component.UI
import de.znt.pac.PacConfig
import de.znt.pac.ProcessAutomationController
import de.znt.pac.TiConfig
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.uiflow.components.dialog.NotificationDialog
import de.znt.services.file.FileService
import de.znt.services.restclient.RestClientService
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

import java.nio.charset.StandardCharsets
import java.util.regex.Matcher
import java.util.regex.Pattern

@CompileStatic
@Deo(description = '''
This DEO handles the redirection of a web client based on the provided equipment ID.<br/><br/>
It performs the following operations:
<ul>
  <li>Splits the <b>equipmentId</b> to determine if it includes an application and instance. If both are present, it redirects the web client to the specified application and instance using <b>redirectWebClient</b>.</li>
  <li>If only the equipment ID is provided, it attempts to retrieve the instance from the PAC OM using <b>getInstanceFromPacOm</b>. If the instance is found, it redirects the web client. Otherwise, it displays a warning notification.</li>
</ul>
The <b>getInstanceFromPacOm</b> method:
<ul>
  <li>Sends a GET request to the PAC OM to retrieve application information.</li>
  <li>Parses the response to find the PAC instance corresponding to the equipment ID.</li>
  <li>Redirects the web client if a matching instance is found.</li>
</ul>
The <b>redirectWebClient</b> method:
<ul>
  <li>Sends a GET request to the PAC OM to retrieve the web client URL for the specified application and instance.</li>
  <li>Parses the response to find the URL and redirects the web client to the found URL.</li>
</ul>
''')
class RetrieveAndRedirectPacOmInstanceUrl_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "RestClientService")
    private RestClientService restClientService

    @DeoBinding(id = "EquipmentId")
    private String equipmentId

    @DeoExecute
    public void execute()
    {

        String[] split = equipmentId.split("#")

        if (split.length > 1)
        {
            String application = split[0]
            String instance = split[1]
            String tenant = split[2]
            redirectWebClient(application, instance, tenant)
        }
        else
        {
            def fileService = ProcessAutomationController.getProcessAutomationController().getDeoManager().getGlobalBindingParameter(FileService.class)
            def path = PacConfig.getStringProperty("RedirectPacUI.RemotePath","")
            def user = PacConfig.getStringProperty("RedirectPacUI.User","")
            def password = PacConfig.getStringProperty("RedirectPacUI.Password","")

            try {
                String instance = getInstanceFromPacOm()
                if (instance == null)
                {
                    if (fileService.isFileExists(path, equipmentId, user, password))
                    {
                        def url = new String(fileService.readFile(path, equipmentId, user, password))
                        if (!url.isEmpty())
                        {
                            redirectWebClient(url)
                        }
                        else
                        {
                            NotificationDialog.createWarn("Looking for ${equipmentId}...", "Seems like '${equipmentId}' does not belongs to this space").open()
                        }
                    }
                    else
                    {
                        NotificationDialog.createWarn("Looking for ${equipmentId}...", "Seems like '${equipmentId}' does not belongs to this space").open()
                    }
                }
            }
            catch (Exception ex)
            {
                if (fileService.isFileExists(path, equipmentId, user, password))
                {
                    def url = new String(fileService.readFile(path, equipmentId, user, password))
                    redirectWebClient(url)
                }
                else
                {
                    NotificationDialog.createWarn("Looking for ${equipmentId}...", "Seems like '${equipmentId}' does not belongs to this space").open()
                }
            }
        }
    }

    private String getInstanceFromPacOm()
    {
        String[] tenant = TiConfig.getPacOmMultiTenantURLExtension().split(",")
        String applicationFilter = TiConfig.getPacOmApplicationFilter()

        def instance = null
        def foundInstance = false

        for (entry in tenant)
        {
            def entryTenant = "?tenant=" + entry
            String resourcePath = "/application" + entryTenant
            def responseData = restClientService.sendGet(resourcePath, StandardCharsets.UTF_8, new HashMap())

            Pattern pattern = Pattern.compile("\"(.*?)\"")
            Matcher matcher = pattern.matcher(responseData)

            while (matcher.find())
            {
                def findPac = false
                def application = matcher.group(1)

                if (applicationFilter != "")
                {
                    if (application =~ /(/ + applicationFilter + /)/)
                    {
                        findPac = true
                    }
                }
                else
                {
                    findPac = true
                }

                if (findPac == true)
                {
                    logger.info("Look for ${equipmentId} in '$application' application")
                    instance = findPacInstance(application, entryTenant)
                    if (instance != null)
                    {
                        redirectWebClient(application, instance, entryTenant)
                        foundInstance = true
                        break
                    }
                }
            }
            if (foundInstance == true)
            {
                break
            }
        }

        return instance
    }

    String findPacInstance(String application, tenant)
    {
        String resourcePath = "/application/$application/instance" + tenant
        def responseData = restClientService.sendGet(resourcePath, StandardCharsets.UTF_8, new HashMap())
        Pattern pattern = Pattern.compile("\"(.*?)\"")
        Matcher matcher = pattern.matcher(responseData)
        while (matcher.find())
        {
            def value = matcher.group(1)
            if (value.equals(equipmentId))
            {
                logger.info("Found ${equipmentId} in '$application' application!")
                return value
            }
        }

        return null
    }

    void redirectWebClient(String application, String instance, String tenant)
    {
        String resourcePath = "/application/$application/instance/$instance/webclient/Operator%20UI/" + tenant
        def responseData = restClientService.sendGet(resourcePath, StandardCharsets.UTF_8, new HashMap())
        logger.info("Final response: $responseData")
        Pattern pattern = Pattern.compile("\"(.*?)\"")
        Matcher matcher = pattern.matcher(responseData)
        def url = "placeHolder"
        while (matcher.find())
        {
            def value = matcher.group(1)
            logger.info("$value")
            if (value.equals("link"))
            {
                url = ""
            }
            else
            {
                if (url.equals("placeHolder"))
                {
                    continue
                }
                else if (url.length() == 0)
                {
                    url = value
                }
            }
        }
        redirectWebClient(url)
    }

    void redirectWebClient(String url)
    {
        //PAC instance to host rest server, so that this standalone PAC can make REST client API call to PAC instance and get response.

        logger.info("URL = $url")
        if (!url.equals("placeHolder") && url.length() > 0)
        {
            def page = UI.getCurrent().getPage()
            logger.info(page == null)
            if (page != null)
            {
                page.executeJs("window.location.href = '$url';")
            }

            //            ScriptEngineManager manager = new ScriptEngineManager()
            //            def engine = manager.getEngineByName("nashorn")
            //            def js = """
            //                location.replace("https://www.geeksforgeeks.org/");
            //            """
            //
            //            engine.eval(js)

            //            response.setStatus(302) // Set the HTTP status code to 302 for a temporary redirect
            //            response.setHeader("Location", url) // Set the target URL for the redirect
            //            response.sendRedirect(url) // Alternatively, you can use this method
            //
            //            // Optionally, you can include a message in the response body
            //            response.setContentType("text/html")
            //            response.getWriter().println("You will be redirected to $equipmentId PAC UI shortly...")
            //
            //            // Don't forget to return or end the response
            //            response.flushBuffer()

        }
    }
}