package eap.EapSendGenOpcenterRejectBinCode

import de.znt.discretemfg.domainobject.job.TiProcessJob
import de.znt.discretemfg.domainobject.material.Container
import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.services.emap.operation.schema.StripInfo
import org.apache.commons.logging.*
import groovy.transform.CompileStatic
import de.znt.pac.deo.annotations.*
import de.znt.ti.scenario.TiOutbound_OPCENTER
import de.znt.ti.scenario.TiOutbound_EMAP
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiLotRejects

@CompileStatic
@Deo(description = '''
Auto submit the eMAP defects to OpCenter<br/>
<b></b>
''')
class EapSendGenOpcenterRejectBinCode_1 {

    @DeoBinding
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding
    TiOutbound_OPCENTER tiOutboundOPCENTER

    @DeoBinding
    TiOutbound_EMAP tiOutboundEMAP

    //@DeoBinding
    //TiContainer tiContainer

    @DeoBinding
    Boolean includeBinCodes = true

    @DeoBinding
    TiProcessJob tiProcessJob

    @DeoExecute
    public void execute() {
        for (TiContainer tiContainer : tiProcessJob.getContainers())
        {
            String lotId = tiContainer.getId()
            String processArea = tiContainer.getProcessArea()
            String goodQtyBinCode = TiConfig.getEMapGoodBinCode()
            String previousGoodQtyBinCode = TiConfig.getEMAPPreviousGoodBinCode()
            String falloutQtyBinCode = TiConfig.getEMAPFalloutBinCode()

            List<String> opCenterRejectBinCodes = tiOutboundOPCENTER.handleQueryItemRejectsLossReason(lotId)

            HashMap<String, Object> rejectBinCodeMap = new HashMap<String, Object>()

            def totalGoodQty = 0
            def totalRejectQty = 0
            def falloutQty = 0
            // Get all strips BinCodes from EMAP
            HashMap<String, Object> emapBinCodeMap = getEMapBinCode(lotId, processArea)
            def lotStrips = tiContainer.getItems()
            lotStrips.each { it ->
                {
                    def eMapBinCodeSortedMap = emapBinCodeMap.findAll { emapit -> emapit.key.startsWith(it.getId()) }
                    String stripId = ''
                    eMapBinCodeSortedMap.findAll { entry ->
                        stripId = entry.getKey()
                        def binCodes = entry.getValue() as HashMap
                        binCodes.each { code ->
                            Integer k = code.getKey() as Integer
                            def binCode = k.toString()
                            Integer qty = code.getValue() as Integer
                            if (binCode.equals(goodQtyBinCode)) {
                                totalGoodQty = totalGoodQty + qty
                            } else if (!binCode.equals(previousGoodQtyBinCode)) {
                                def bMatchedCode = false
                                def matchedCodes = opCenterRejectBinCodes.findAll { it.startsWith(binCode + "_") }
                                matchedCodes.each { rejectCode ->
                                    def map = new HashMap()
                                    map.put(rejectCode, qty)
                                    rejectBinCodeMap.put(stripId, map) // Fill reject

                                    totalRejectQty = totalRejectQty + qty
                                    bMatchedCode = true
                                }

                                if (!bMatchedCode) {
                                    falloutQty = falloutQty + qty
                                }
                            }
                        }
                    }
                    if (falloutQty > 0) {
                        def falloutMap = new HashMap()
                        if (!falloutQtyBinCode.isEmpty()) {
                            falloutMap.put(falloutQtyBinCode, falloutQty)
                            rejectBinCodeMap.put(it.getId() + "_FALLOUT", falloutMap)
                        }
                    }
                    falloutQty = 0
                }
            }


            logger.info("Reject Bin Code Map: " + rejectBinCodeMap)
            createLotRejectItem(rejectBinCodeMap, tiContainer)

            // Auto submit defects
            def lotRejects = tiContainer.getLotRejects()
            if (lotRejects != null && lotRejects.size() > 0) {
                tiOutboundOPCENTER.handleSubmitLotRejects(tiContainer)
            }
        }
    }

    private void createLotRejectItem(HashMap<String, Object> rejectMap, TiContainer tiContainer) {
        rejectMap.each { it ->
            String stripIdAndBinCode = it.getKey() as String
            def map = it.getValue() as HashMap
            map.each { reject ->
                {
                    def rejectReason = reject.getKey() as String
                    def rejectQty = reject.getValue() as Integer
                    if (rejectQty > 0) {
                        def stripId = stripIdAndBinCode.split("_")[0]
                        Optional<Item> opt = tiContainer.getItemById(stripId)
                        def rejectQtyStr = rejectQty.toString()
                        if (opt.isPresent()) {
                            def item = opt.get()

                            String lotRejectId = stripIdAndBinCode
                            def existingItem = tiContainer.getLotRejectsById(lotRejectId)
                            if (existingItem.isPresent()) {
                                def tiLotReject = existingItem.get()
                                tiContainer.removeLotRejects(tiLotReject)
                            }

                            TiLotRejects lotRejects = new TiLotRejects(lotRejectId)
                            lotRejects.setRejectCategory("EQUIPMENT");
                            lotRejects.setWaferRejectsType("WHOLE");
                            lotRejects.setLossReason(rejectReason);
                            lotRejects.setDefectQty(rejectQtyStr);
                            lotRejects.setWaferScribeNumber(item.getId());

                            tiContainer.addLotRejects(lotRejects)
                            tiContainer.notifyListeners()
                        }
                    }
                }
            }
        }
    }

    private HashMap<String, Object> getEMapBinCode(String lotId, String processArea) {
        HashMap<String, Object> emapBinCodeMap = new HashMap<String, Object>()

        def parameters = new HashMap<String, Object>()
        parameters.put(TiEmapConstant.LOT_ID, lotId)
        parameters.put(TiEmapConstant.MFG_AREA, processArea)
        parameters.put(TiEmapConstant.INCLUDE_BIN_CODES, includeBinCodes)

        def result = tiOutboundEMAP.handleGetLotStripMapInfo(parameters)
        def strips = result.get(TiEmapConstant.STRIPS) as List<StripInfo>
        strips.each { strip ->
            {
                def binCodes = strip.getBinCodes()
                binCodes.each { binCode ->
                    {
                        def stripId = binCode.getStripId()
                        def code = binCode.getBinCode()
                        def count = binCode.getCount()

                        logger.info("Strip ${stripId}, BinCodes = $code: $count")
                        def map = new HashMap()
                        map.put(code, count)
                        emapBinCodeMap.put(stripId + "_" + code, map)
                    }
                }
            }
        }

        return emapBinCodeMap
    }

}