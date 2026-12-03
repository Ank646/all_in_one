/*
 * Copyright (c) 2025, by znt Zentren fuer Neue Technologien GmbH.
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

package mcmc.McmcGetMcmSequence

import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.services.mcmc.McmcConstant
import de.znt.services.mcmc.McmcService
import de.znt.services.mcmc.operation.GetDeviceRequest
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO calls the external MCMC service to retrieve MCM sequence information for a given lot device.<br/><br/>
It constructs a <b>GetDeviceRequest</b> using the <b>lotDevice</b> parameter and calls <b>/mcmc?deviceId={lotDevice}</b>.<br/><br/>
The response is used to set the following container properties:<br/>
<ul>
<li><b>IsMcmLot</b> &mdash; true if deviceMatch is not "not_mcm" and not "device_a".</li>
<li><b>TotalMcmPass</b> &mdash; total number of MCM passes: 1 if only deviceMcmA has a value, 2 if A and B, 3 if A through C, 4 if all A through D.</li>
<li><b>CurrentMcmPass</b> &mdash; current pass number derived from deviceMatch: device_a=1, device_b=2, device_c=3, device_d=4.</li>
</ul>
''')
class McmcGetMcmSequence_1
{
    // Static constant to avoid recreating the map on every execution
    private static final Map<String, Integer> DEVICE_MATCH_MAP = [
        "device_a": 1,
        "device_b": 2,
        "device_c": 3,
        "device_d": 4
    ].asImmutable()

    // Static constant for string comparison
    private static final String NULL_STRING = "NULL"

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "McmcService")
    McmcService mcmcService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoBinding(id = "Container")
    TiContainer container

    @DeoExecute()
    public void execute()
    {
        String lotDevice = parameters.get(McmcConstant.LOT_DEVICE) as String

        GetDeviceRequest request = new GetDeviceRequest()
        request.setLotDevice(lotDevice)
        request.generateResourcePath()

        def response = mcmcService.getDevice(request)
        def mcmc = response.getMcmc()

        // Throw exception if no MCMC data available
        if (mcmc == null) {
            throw new DeoExecutionException("No MCMC data returned for lot device: ${lotDevice}")
        }

        def propertyContainer = container.getPropertyContainer()

        // Cache deviceMatch value to avoid multiple method calls
        String deviceMatch = mcmc.getDeviceMatch()

        // Set IsMcmLot flag: true if deviceMatch indicates an MCM lot (not "not_mcm" and not the first pass "device_a")
        propertyContainer.setBoolean("IsMcmLot", deviceMatch != "not_mcm" && deviceMatch != "device_a")

        // Calculate total MCM passes using a Set to ensure unique device counting
        // This prevents duplicate counting if the same device ID appears multiple times
        // Initialize with capacity of 4 since we know the maximum size
        Set<String> uniqueDeviceSet = new HashSet<>(4)

        // Always add the primary device ID (device A)
        uniqueDeviceSet.add(mcmc.getDeviceId())

        // Check and add additional MCM devices (B, C, D) if they are valid
        String deviceB = mcmc.getDeviceMcmB()
        if (deviceB != null && deviceB != "NULL" && !deviceB.isBlank()) {
            uniqueDeviceSet.add(deviceB)
            String deviceC = mcmc.getDeviceMcmC()
            if (deviceC != null && deviceC != "NULL" && !deviceC.isBlank()) {
                uniqueDeviceSet.add(deviceC)
                String deviceD = mcmc.getDeviceMcmD()
                if (deviceD != null && deviceD != "NULL" && !deviceD.isBlank()) {
                    uniqueDeviceSet.add(deviceD)
                }
            }
        }
        // Log unique devices for debugging/auditing
        logger.info("Total MCM devices for lot ${lotDevice}: ${uniqueDeviceSet}")

        // Set TotalMcmPass to the count of unique devices
        int totalMcmPass = uniqueDeviceSet.size()
        propertyContainer.setInteger("TotalMcmPass", totalMcmPass)

        // Map deviceMatch value to the current MCM pass number using static constant
        Integer currentPass = DEVICE_MATCH_MAP.get(deviceMatch)
        if (currentPass != null) {
            propertyContainer.setInteger("CurrentMcmPass", currentPass)
        }
    }

}