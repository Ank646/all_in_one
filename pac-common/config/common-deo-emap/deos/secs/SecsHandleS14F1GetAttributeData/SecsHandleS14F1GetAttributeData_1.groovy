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

package secs.SecsHandleS14F1GetAttributeData

import de.znt.discretemfg.domainobject.job.TiProcessJobManager
import de.znt.discretemfg.domainobject.material.Item
import de.znt.discretemfg.domainobject.material.TiContainer
import de.znt.discretemfg.domainobject.resource.Equipment
import de.znt.pac.TiConfig
import de.znt.pac.TiEmapConstant
import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoBinding
import de.znt.pac.deo.annotations.DeoExecute
import de.znt.pac.deo.annotations.DeoTriggerReference
import de.znt.pac.deo.error.DeoExecutionException
import de.znt.pac.domainobject.wrapper.TiEquipmentWrapper
import de.znt.pac.domainobject.wrapper.TiItemWrapper
import de.znt.pac.resources.i18n.PacAllI18n
import de.znt.pac.util.TiUtils
import de.znt.services.emap.operation.schema.E142StripMapData
import de.znt.services.emap.operation.schema.G84StripMapData
import de.znt.services.emap.operation.schema.G84StripMapData.Cell
import de.znt.services.restclient.RestException
import de.znt.services.secs.dto.S14F2GetAttrData
import de.znt.services.secs.dto.S14F2GetAttrDataDto
import de.znt.ti.scenario.TiOutbound
import de.znt.ti.scenario.TiOutbound_EMAP
import de.znt.zsecs.SecsMessage
import de.znt.zsecs.composite.SecsAsciiItem
import de.znt.zsecs.composite.SecsComposite
import de.znt.zsecs.composite.SecsU1Item
import de.znt.zsecs.composite.SecsU4Item
import groovy.transform.CompileStatic
import org.apache.commons.logging.Log
import org.apache.commons.logging.LogFactory

@CompileStatic
@Deo(description = '''
This DEO handles S14F1 requests from equipment to retrieve attribute data (strip map).<br/><br/>
It processes the incoming SECS message to extract the strip map ID and requested data attributes such as rows, columns, origin location, lot ID, cell grade, and cell status. If the strip map ID or requested data is invalid, an exception is thrown.
The DEO then delegates the request to the external <b>eMap</b> system using the <b>handleGetStripMap</b> method to obtain the strip map data. 
The retrieved data is used to populate the response message, which is built and returned as an <b>S14F2GetAttrData</b> message.
''',
    delegates = [
        @DeoTriggerReference(id = TiOutbound_EMAP.TRIGGER_GET_STRIP_MAP, category = TiOutbound.CATEGORY_EMAP, provider = TiOutbound.PROVIDER)
    ])
class SecsHandleS14F1GetAttributeData_1
{

    @DeoBinding(id = "Logger")
    private Log logger = LogFactory.getLog(getClass())

    @DeoBinding(id = "TiOutbound_EMAP")
    private TiOutbound_EMAP tiOutboundEMAP

    @DeoBinding(id = "TiProcessJobManager")
    private TiProcessJobManager tiProcessJobManager

    @DeoBinding
    Equipment equipment

    @DeoExecute(input = ["SecsMessage"], result = "Result")
    public SecsMessage execute(SecsMessage secsMessage)
    {
        def response = new S14F2GetAttrData()
        def objectData = response.getData().getObjectDataList().addObjectData()
        response.getData().getAcknowledgeState().setOBJACK((short) 0)

        def objectAttributeList = objectData.getAttributeList()
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute rowsAttribute;
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute columnsAttribute;
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute originLocationAttribute;
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute lotIDAttribute;
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute cellGradeAttribute;
        S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute cellStatusAttribute;

        def isGetRows = false;
        def isGetColumns = false;
        def isGetOriginLocation = false;
        def isGetLotId = false;
        def isGetCellStatus = false;
        def isGetCellGrade = false;

        def stripMapIdList = secsMessage.getData().getValueList().get(2) as SecsComposite;
        if (stripMapIdList.getSize() == 0)
        {
            throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPISEMPTYLISTERROR_MESSAGE))
        }

        def stripMapIdAsciiItem = stripMapIdList.getValueList().get(0) as SecsAsciiItem
        def stripMapId = stripMapIdAsciiItem.getString()
        if (stripMapId == "" || stripMapId == null)
        {
            throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPIDISINVALIDERROR_MESSAGE))
        }

        /*
        Index 4 = Follow Wirebond Standard
         */
        def requestStripMapData = secsMessage.getData().getValueList().get(4) as SecsComposite;
        if (requestStripMapData.getSize() == 0)
        {
            throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_REQUESTEMPTYCALIBRATIONDATAERROR_MESSAGE))
        }

        def requestStripMapDataList = requestStripMapData.getValueList() as List<SecsAsciiItem>
        for (def requestDataComponent : requestStripMapDataList)
        {
            def requestData = requestDataComponent.getString()
            if (requestData.equalsIgnoreCase(TiEmapConstant.ROWS))
            {
                isGetRows = true
                rowsAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else if (requestData.equalsIgnoreCase(TiEmapConstant.COLUMNS))
            {
                isGetColumns = true
                columnsAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else if (requestData.equalsIgnoreCase(TiEmapConstant.ORIGIN_LOCATION))
            {
                isGetOriginLocation = true
                originLocationAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else if (requestData.equalsIgnoreCase(TiEmapConstant.LOT_ID))
            {
                isGetLotId = true
                lotIDAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else if (requestData.equalsIgnoreCase(TiEmapConstant.CELL_GRADE))
            {
                isGetCellGrade = true
                cellGradeAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else if (requestData.equalsIgnoreCase(TiEmapConstant.CELL_STATUS))
            {
                isGetCellStatus = true
                cellStatusAttribute = objectAttributeList.addAttribute().setATTRID(new SecsAsciiItem(requestData))
            }
            else
            {
                throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_UNABLEGETCALIBRATIONDATAERROR_MESSAGE, requestData))
            }
        }

        TiContainer tiContainer = getContainerFromProcessJobManager(stripMapId)
        if (tiContainer != null)
        {
            if (tiContainer.isAllowNoMap())
            {
                generateDummyMap(tiContainer, isGetRows, rowsAttribute, isGetColumns, columnsAttribute, isGetOriginLocation, originLocationAttribute, isGetLotId, lotIDAttribute, isGetCellStatus, cellStatusAttribute, stripMapId, isGetCellGrade,
                                 cellGradeAttribute)
            }
            else
            {
                def mapFormat = TiConfig.getEMapStripMapFormat()

                def parameters = new HashMap<String, Object>();
                parameters.put(TiEmapConstant.STRIP_ID, stripMapId)
                parameters.put(TiEmapConstant.MAP_FORMAT, mapFormat)
                def currentPassStr = tiContainer.getCurrentDie()
                def currentPass = currentPassStr.toInteger()
                parameters.put(TiEmapConstant.CURRENT_PASS, currentPass)
                def totalPassStr = tiContainer.getTotalDies()
                def totalPass = totalPassStr.toInteger()
                parameters.put(TiEmapConstant.TOTAL_PASS, totalPass)
                def conversionModel = TiConfig.getEmapConversionModel()
                parameters.put(TiEmapConstant.CONVERSION_MODEL, conversionModel)

                try
                {
                    def emapResult = tiOutboundEMAP.handleGetStripMap(parameters)
                    def stripMapData = emapResult.get(TiEmapConstant.STRIP_MAP_DATA)

                    if (stripMapData == null)
                    {
                        throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_STRIPMAPDATAISNULLERROR_MESSAGE, stripMapId))
                    }

                    if (stripMapData instanceof E142StripMapData)
                    {
                        //            stripMapData.getSubstrateMaps().each {it ->
                        //                def binCodes = it.getOverlay().getBinCodeMap().getBinCodes()
                        //                binCodes.each {binCode ->
                        //                    binCode.getBinCodeList()each {item ->
                        //                        logger.info(item)
                        //                    }
                        //                }
                        //            }
                    }
                    else if (stripMapData instanceof G84StripMapData)
                    {
                        def emapStripId = stripMapData.getStripId()
                        def cellsHashMap = stripMapData.getCells()

                        if (stripMapId != emapStripId)
                        {
                            throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_EQUIPMENTSTRIPIDNOTMATCHERROR_MESSAGE, stripMapId, emapStripId))
                        }

                        if (isGetRows)
                        {
                            def emapRows = stripMapData.getRows() as Long
                            rowsAttribute.setATTRDATA(new SecsU4Item(emapRows))
                        }

                        if (isGetColumns)
                        {
                            def emapColumns = stripMapData.getColumns() as Long
                            columnsAttribute.setATTRDATA(new SecsU4Item(emapColumns))
                        }

                        if (isGetOriginLocation)
                        {
                            def emapOriginLocation = stripMapData.getOriginLocation() as Short
                            originLocationAttribute.setATTRDATA(new SecsU1Item(emapOriginLocation))
                        }

                        if (isGetLotId)
                        {
                            def lotId = tiContainer.getId()
                            lotIDAttribute.setATTRDATA(new SecsAsciiItem(lotId))
                        }

                        if (isGetCellStatus)
                        {
                            def cellStatusList = new SecsComposite()
                            cellStatusList = constructResponseCellFormat(cellStatusList, cellsHashMap, false)
                            cellStatusAttribute.setATTRDATA(cellStatusList)

                            Optional<Item> itemOptional = tiContainer.getItemById(stripMapId)
                            Item item = itemOptional.get()
                            TiItemWrapper tiItemWrapper = new TiItemWrapper(item)
                            tiItemWrapper.setStripCellStatus(getCellStatusArray(cellsHashMap))
                        }

                        if (isGetCellGrade)
                        {
                            def cellGradeList = new SecsComposite()
                            cellGradeList = constructResponseCellFormat(cellGradeList, cellsHashMap, true)
                            cellGradeAttribute.setATTRDATA(cellGradeList)
                        }
                    }
                }
                catch (Exception e)
                {
                    def rootCause = TiUtils.getExceptionRootCause(e)
                    if (rootCause instanceof RestException)
                    {
                        def stripMapNotExist = rootCause.getMessage().toLowerCase().contains("stripmap not exists")
                        if (stripMapNotExist)
                        {
                            def isHandleMissingStripEnabled = TiConfig.isHandleMissingStripEnabled();
                            if (isHandleMissingStripEnabled)
                            {
                                generateDummyMap(tiContainer, isGetRows, rowsAttribute, isGetColumns, columnsAttribute, isGetOriginLocation, originLocationAttribute, isGetLotId, lotIDAttribute, isGetCellStatus, cellStatusAttribute, stripMapId,
                                                 isGetCellGrade,
                                                 cellGradeAttribute)
                            }
                        }
                    }

                    rootCause.printStackTrace()
                }
            }
        }
        else
        {
            // When Strip ID not found in container, generate dummy strip map based on current processing container
            def isHandleMissingStripEnabled = TiConfig.isHandleMissingStripEnabled();
            if (isHandleMissingStripEnabled)
            {
                def currentContainerId = new TiEquipmentWrapper(equipment).getCurrentContainerId()
                def optional = tiProcessJobManager.getContainerByContainerId(currentContainerId)
                if (optional.isPresent())
                {
                    def currentContainer = optional.get()
                    generateDummyMap(currentContainer, isGetRows, rowsAttribute, isGetColumns, columnsAttribute, isGetOriginLocation, originLocationAttribute, isGetLotId, lotIDAttribute, isGetCellStatus, cellStatusAttribute, stripMapId,
                                     isGetCellGrade,
                                     cellGradeAttribute)
                }
            }
        }

        objectData.setOBJID(new SecsAsciiItem(stripMapId))

        return response.buildMessage()
    }

    private void generateDummyMap(TiContainer tiContainer, boolean isGetRows, S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute rowsAttribute, boolean isGetColumns,
                                  S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute columnsAttribute, boolean isGetOriginLocation,
                                  S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute originLocationAttribute, boolean isGetLotId, S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute lotIDAttribute,
                                  boolean isGetCellStatus, S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute cellStatusAttribute, String stripMapId, boolean isGetCellGrade,
                                  S14F2GetAttrDataDto.Data.ObjectDataList.ObjectData.AttributeList.Attribute cellGradeAttribute)
    {
        def emapRows = tiContainer.getNumberOfRows()
        def emapColumns = tiContainer.getNumberOfCols()
        def emapOriginLocation = TiConfig.getDummyStripOriginLocation() as Short
        def cellsHashMap = new LinkedHashMap<String, Cell>()
        for (int row = 0; row < emapRows; row++)
        {
            def cell = new Cell()
            def grades = new ArrayList<String>()
            def status = new ArrayList<String>()
            for (int col = 0; col < emapColumns; col++)
            {
                grades.add(TiConfig.getDummyStripGrade())
                status.add(TiConfig.getDummyStripStatus())
            }

            cell.setCellGrade(grades.toArray(new String[grades.size()]) as String[])
            cell.setCellStatus(status.toArray(new String[status.size()]) as String[])

            cellsHashMap.put((row + 1) + "", cell)
        }

        if (isGetRows)
        {
            rowsAttribute.setATTRDATA(new SecsU4Item(emapRows))
        }

        if (isGetColumns)
        {
            columnsAttribute.setATTRDATA(new SecsU4Item(emapColumns))
        }

        if (isGetOriginLocation)
        {
            originLocationAttribute.setATTRDATA(new SecsU1Item(emapOriginLocation))
        }

        if (isGetLotId)
        {
            def lotId = tiContainer.getId()
            lotIDAttribute.setATTRDATA(new SecsAsciiItem(lotId))
        }

        if (isGetCellStatus)
        {
            def cellStatusList = new SecsComposite()
            cellStatusList = constructResponseCellFormat(cellStatusList, cellsHashMap, false)
            cellStatusAttribute.setATTRDATA(cellStatusList)

            Optional<Item> itemOptional = tiContainer.getItemById(stripMapId)
            if (itemOptional.isPresent())
            {
                Item item = itemOptional.get()
                TiItemWrapper tiItemWrapper = new TiItemWrapper(item)
                tiItemWrapper.setStripCellStatus(getCellStatusArray(cellsHashMap))
            }
        }

        if (isGetCellGrade)
        {
            def cellGradeList = new SecsComposite()
            cellGradeList = constructResponseCellFormat(cellGradeList, cellsHashMap, true)
            cellGradeAttribute.setATTRDATA(cellGradeList)
        }
    }

    private TiContainer getContainerFromProcessJobManager(String requestStripMapId)
    {
        def processJobList = tiProcessJobManager.getProcessJobs()
        for (def processJob : processJobList)
        {
            Optional<TiContainer> tiContainerOptional = processJob.getContainerByItemId(requestStripMapId)
            if (tiContainerOptional.isPresent())
            {
                return tiContainerOptional.get()
            }
        }

        return null
        //        throw new DeoExecutionException(PacAllI18n.localize(de.znt.pac.TiCommonI18n.SECSHANDLESECSS14F1GETCALIBRATIONDATA_FAILTOFINDCONTAINERSTRIPIDERROR_MESSAGE, requestStripMapId))
    }

    private SecsComposite constructResponseCellFormat(SecsComposite cellList, LinkedHashMap<String, Cell> cellsHashMap, boolean isCellGrade)
    {
        for (def cellValue : cellsHashMap.values())
        {
            if (isCellGrade)
            {
                def cellGradeArray = cellValue.getCellGrade()
                for (def cellGrade : cellGradeArray)
                {
                    def shortCellGrade = cellGrade as short
                    cellList.add(new SecsU1Item(shortCellGrade))
                }
            }
            else
            {
                def cellStatusArray = cellValue.getCellStatus()
                for (def cellStatus : cellStatusArray)
                {
                    def shortCellGrade = cellStatus as short
                    cellList.add(new SecsU1Item(shortCellGrade))
                }
            }
        }

        return cellList
    }

    private List<Integer> getCellStatusArray(LinkedHashMap<String, Cell> cellsHashMap)
    {
        List<Integer> cellStatusList = new ArrayList<>()
        for (def cellValue : cellsHashMap.values())
        {
            def cellStatusArray = cellValue.getCellStatus()
            for (def cellStatus : cellStatusArray)
            {
                def shortCellGrade = cellStatus as Integer
                cellStatusList.add(shortCellGrade)
            }
        }

        return cellStatusList
    }

}