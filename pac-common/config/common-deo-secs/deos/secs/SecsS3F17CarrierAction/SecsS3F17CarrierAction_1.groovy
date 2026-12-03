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

package secs.SecsS3F17CarrierAction

import de.znt.pac.DeoConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.util.TiUtils
import de.znt.services.secs.SecsGemService
import de.znt.services.secs.dto.S3F17CarrierActionRequest
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import de.znt.zsecs.composite.SecsU1Item
import de.znt.zsecs.composite.SecsU4Item
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
Describe your DEO here.<br/>
<b>You can use HTML tags.</b>
''')
class SecsS3F17CarrierAction_1
{

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    Map<String, Object> parameters

    @DeoBinding
    String serviceName

    SecsGemService secsGemService

    @DeoExecute
    public void execute()
    {
        secsGemService = TiUtils.getSecsService(serviceName)

        def dataId = parameters.get(DeoConstant.PARAM_DATA_ID) as String
        def action = parameters.get(DeoConstant.PARAM_CARRIER_ACTION) as String
        def carrierId = parameters.get(DeoConstant.PARAM_CARRIER_ID) as String
        def ptn = parameters.get(DeoConstant.PARAM_PTN) as Short
        def carrierAttributes = parameters.get(DeoConstant.PARAM_CARRIER_ATTRIBUTES) as Map<String, Object>

        def request = new S3F17CarrierActionRequest()
        def data = request.getData()
        data.setDataId(TiUtils.createSecsVariableItem(secsGemService.getSecsDataTypeConfig().getTypeForDATAID(), dataId))
        data.setCarrierAction(action)
        data.setCarrierId(carrierId)
        data.setPtn(new SecsU1Item(ptn))
        if (carrierAttributes != null)
        {
            def entrySet = carrierAttributes.entrySet()
            entrySet.forEach {entry ->
                {
                    def attribute = request.getData().getCarrierAttributes().addCarrierAttribute()
                    def value = entry.getValue()
                    if (value instanceof String)
                    {
                        attribute.setCarrierAttributeId(entry.getKey() as String)
                        attribute.setCarrierAttributeData(new SecsAsciiItem(value as String))
                    }
                    else if (value instanceof Short)
                    {
                        attribute.setCarrierAttributeId(entry.getKey() as String)
                        attribute.setCarrierAttributeData(new SecsU1Item(value as Short))
                    }
                    else if (value instanceof LinkedHashMap) // ContentMap under this block
                    {
                        attribute.setCarrierAttributeId(entry.getKey() as String)
                        def outerList = new SecsComposite()
                        value.entrySet().forEach {mapEntry ->
                            {
                                def mapValue = mapEntry.getValue() as ArrayList

                                def innerList = new SecsComposite()
                                mapValue.forEach {itm ->
                                    {
                                        innerList.add(new SecsAsciiItem(itm as String))
                                    }
                                }
                                outerList.add(innerList)
                            }
                        }
                        attribute.setCarrierAttributeData(outerList)
                    }
                    else if (value instanceof ArrayList) // SlotMap under this block
                    {
                        attribute.setCarrierAttributeId(entry.getKey() as String)
                        def oneListOnly = new SecsComposite()
                        value.forEach {itm ->
                            {
                                if (itm instanceof String)
                                {
                                    oneListOnly.add(new SecsAsciiItem(itm)) // Data type for slot vary by equipment type
                                }
                                else if (itm instanceof Integer)
                                {
                                    oneListOnly.add(new SecsU1Item(itm as Short)) // Data type for slot vary by equipment type
                                }
                                else
                                {
                                    throw new DeoExecutionException("Unsupported type: ${itm.getClass().getSimpleName()}")
                                }
                            }
                        }
                        attribute.setCarrierAttributeData(oneListOnly)
                    }
                }
            }
        }

        secsGemService.sendS3F17CarrierActionRequest(request)
    }
}