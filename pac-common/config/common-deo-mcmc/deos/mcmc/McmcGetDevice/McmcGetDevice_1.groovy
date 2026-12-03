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

package mcmc.McmcGetDevice

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.services.mcmc.McmcService
import de.znt.services.mcmc.McmcConstant
import de.znt.services.mcmc.operation.GetDeviceRequest
import de.znt.services.mcmc.operation.schema.Device
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO makes an API call to the external MCMC service to retrieve device information based on frame wafer ID and lot device.<br/><br/>
It constructs a <b>GetDeviceRequest</b> with parameters such as frame wafer ID and lot device.
The response is processed to extract details including wafer ID, frame ID, fab lot, matches, devices, and MCMC information.
These values are then stored in a result map and returned for further use.
''')
class McmcGetDevice_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "McmcService")
    McmcService mcmcService

    @DeoBinding(id = "Parameters")
    Map parameters

    @DeoExecute(result = "Result")
    public Map execute()
    {
        def frameWaferId = parameters.get(McmcConstant.FRAME_WAFER_ID)
        def lotDevice = parameters.get(McmcConstant.LOT_DEVICE)

        def request = new GetDeviceRequest()
        request.setFrameWaferId(frameWaferId as String)
        request.setLotDevice(lotDevice as String)
        request.generateResourcePath()

        def response = mcmcService.getDevice(request)
        def result = new HashMap<String, Object>()

        result.put(McmcConstant.WAFER_ID, response.getWaferId())
        result.put(McmcConstant.FRAME_ID, response.getFrameId())
        result.put(McmcConstant.FAB_LOT, response.getFabLot())
        result.put(McmcConstant.MATCHES, response.getMatches())

        if (response.getDevices() != null)
        {
            def deviceList = new ArrayList<Map<String, Object>>()
            response.getDevices().each { Device device ->
                def deviceMap = new HashMap<String, Object>()
                deviceMap.put(McmcConstant.DEVICE, device.getDevice())
                deviceMap.put(McmcConstant.MFG_LOT, device.getMfgLot())
                deviceMap.put(McmcConstant.SMS_LOT, device.getSmsLot())
                deviceMap.put(McmcConstant.ROUTING, device.getRouting())
                deviceMap.put(McmcConstant.PART_NAME, device.getPartName())
                deviceMap.put(McmcConstant.DATE_CODE, device.getDateCode())
                deviceMap.put(McmcConstant.WAFER_NUM, device.getWaferNum())
                deviceList.add(deviceMap)
            }
            result.put(McmcConstant.DEVICES, deviceList)
        }

        if (response.getMcmc() != null)
        {
            def mcmcMap = new HashMap<String, Object>()
            mcmcMap.put(McmcConstant.DEVICE_ID, response.getMcmc().getDeviceId())
            mcmcMap.put(McmcConstant.DEVICE_MATCH, response.getMcmc().getDeviceMatch())
            mcmcMap.put(McmcConstant.DEVICE_MCM_A, response.getMcmc().getDeviceMcmA())
            mcmcMap.put(McmcConstant.DEVICE_MCM_B, response.getMcmc().getDeviceMcmB())
            mcmcMap.put(McmcConstant.DEVICE_MCM_C, response.getMcmc().getDeviceMcmC())
            mcmcMap.put(McmcConstant.DEVICE_MCM_D, response.getMcmc().getDeviceMcmD())
            result.put(McmcConstant.MCMC, mcmcMap)
        }

        if (!response.isSuccessful())
        {
            result.put("errorMessage", response.getErrorMessage())
        }

        return result
    }
}