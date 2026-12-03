
package de.znt.camstar.semisuite.service.dto;

/*
 * Copyright (c) 2020, by znt Zentren fuer Neue Technologien GmbH. 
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


import java.util.*;
import org.w3c.dom.*;
import de.znt.camstar.dto.base.*;

public abstract class WIPMainResponseDto 
    extends CsResponse
{
    
    	
private ResponseData _responseData = (ResponseData)addCsNode(new ResponseData());

public ResponseData getResponseData() 
{
    return _responseData;
}
public void setResponseData(ResponseData value) 
{
   _responseData=value;
}

  	    
public static class ResponseData extends CsNode
{   
    public ResponseData()
    {
        super("__responseData");
    }
    public ResponseData(CsNode node)
    {
        super(node);
    }
    
	    
    
    

//	private CsParameter _wIPDataSetup = initNameChildParameter("WIPDataSetup", false);
//
//public String getWIPDataSetup()
//{
//    return _wIPDataSetup.getValue();
//}
//public CsParameter getWIPDataSetupCsElement()
//{
//    return _wIPDataSetup;
//}
//public void setWIPDataSetup(String value)
//{
//   _wIPDataSetup.setValue(value);
//}


    
    

	private CsParameter _completionMsg = initChildParameter("CompletionMsg", false);
	
public String getCompletionMsg() 
{
    return _completionMsg.getValue();
}
public CsParameter getCompletionMsgCsElement() 
{
    return _completionMsg;
}
public void setCompletionMsg(String value) 
{
   _completionMsg.setValue(value);
}



	private CsParameter _allowBinsDispose = initChildParameter("AllowBinsDispose", false);
	
public String getAllowBinsDispose() 
{
    return _allowBinsDispose.getValue();
}
public CsParameter getAllowBinsDisposeCsElement() 
{
    return _allowBinsDispose;
}
public void setAllowBinsDispose(String value) 
{
   _allowBinsDispose.setValue(value);
}



	private CsParameter _allowBinsInProcess = initChildParameter("AllowBinsInProcess", false);
	
public String getAllowBinsInProcess() 
{
    return _allowBinsInProcess.getValue();
}
public CsParameter getAllowBinsInProcessCsElement() 
{
    return _allowBinsInProcess;
}
public void setAllowBinsInProcess(String value) 
{
   _allowBinsInProcess.setValue(value);
}



	private CsParameter _allowBinsPostProcess = initChildParameter("AllowBinsPostProcess", false);
	
public String getAllowBinsPostProcess() 
{
    return _allowBinsPostProcess.getValue();
}
public CsParameter getAllowBinsPostProcessCsElement() 
{
    return _allowBinsPostProcess;
}
public void setAllowBinsPostProcess(String value) 
{
   _allowBinsPostProcess.setValue(value);
}



	private CsParameter _allowBinsRecording = initChildParameter("AllowBinsRecording", false);
	
public String getAllowBinsRecording() 
{
    return _allowBinsRecording.getValue();
}
public CsParameter getAllowBinsRecordingCsElement() 
{
    return _allowBinsRecording;
}
public void setAllowBinsRecording(String value) 
{
   _allowBinsRecording.setValue(value);
}



	private CsParameter _allowCarrierValidation = initChildParameter("AllowCarrierValidation", false);
	
public String getAllowCarrierValidation() 
{
    return _allowCarrierValidation.getValue();
}
public CsParameter getAllowCarrierValidationCsElement() 
{
    return _allowCarrierValidation;
}
public void setAllowCarrierValidation(String value) 
{
   _allowCarrierValidation.setValue(value);
}



	private CsParameter _allowDummyQty = initChildParameter("AllowDummyQty", false);
	
public String getAllowDummyQty() 
{
    return _allowDummyQty.getValue();
}
public CsParameter getAllowDummyQtyCsElement() 
{
    return _allowDummyQty;
}
public void setAllowDummyQty(String value) 
{
   _allowDummyQty.setValue(value);
}



	private CsParameter _allowNumberOfStrips = initChildParameter("AllowNumberOfStrips", false);
	
public String getAllowNumberOfStrips() 
{
    return _allowNumberOfStrips.getValue();
}
public CsParameter getAllowNumberOfStripsCsElement() 
{
    return _allowNumberOfStrips;
}
public void setAllowNumberOfStrips(String value) 
{
   _allowNumberOfStrips.setValue(value);
}



	private CsParameter _allowRejectsDispose = initChildParameter("AllowRejectsDispose", false);
	
public String getAllowRejectsDispose() 
{
    return _allowRejectsDispose.getValue();
}
public CsParameter getAllowRejectsDisposeCsElement() 
{
    return _allowRejectsDispose;
}
public void setAllowRejectsDispose(String value) 
{
   _allowRejectsDispose.setValue(value);
}



	private CsParameter _allowRejectsInProcess = initChildParameter("AllowRejectsInProcess", false);
	
public String getAllowRejectsInProcess() 
{
    return _allowRejectsInProcess.getValue();
}
public CsParameter getAllowRejectsInProcessCsElement() 
{
    return _allowRejectsInProcess;
}
public void setAllowRejectsInProcess(String value) 
{
   _allowRejectsInProcess.setValue(value);
}



	private CsParameter _allowRejectsPostProcess = initChildParameter("AllowRejectsPostProcess", false);
	
public String getAllowRejectsPostProcess() 
{
    return _allowRejectsPostProcess.getValue();
}
public CsParameter getAllowRejectsPostProcessCsElement() 
{
    return _allowRejectsPostProcess;
}
public void setAllowRejectsPostProcess(String value) 
{
   _allowRejectsPostProcess.setValue(value);
}



	private CsParameter _allowRejectsRecording = initChildParameter("AllowRejectsRecording", false);
	
public String getAllowRejectsRecording() 
{
    return _allowRejectsRecording.getValue();
}
public CsParameter getAllowRejectsRecordingCsElement() 
{
    return _allowRejectsRecording;
}
public void setAllowRejectsRecording(String value) 
{
   _allowRejectsRecording.setValue(value);
}



	private CsParameter _allowSplitUnProcessed = initChildParameter("AllowSplitUnProcessed", false);
	
public String getAllowSplitUnProcessed() 
{
    return _allowSplitUnProcessed.getValue();
}
public CsParameter getAllowSplitUnProcessedCsElement() 
{
    return _allowSplitUnProcessed;
}
public void setAllowSplitUnProcessed(String value) 
{
   _allowSplitUnProcessed.setValue(value);
}



	private CsParameter _autoMoveOut = initChildParameter("AutoMoveOut", false);
	
public String getAutoMoveOut() 
{
    return _autoMoveOut.getValue();
}
public CsParameter getAutoMoveOutCsElement() 
{
    return _autoMoveOut;
}
public void setAutoMoveOut(String value) 
{
   _autoMoveOut.setValue(value);
}



	private CsParameter _autoSetMoveOutQty = initChildParameter("AutoSetMoveOutQty", false);
	
public String getAutoSetMoveOutQty() 
{
    return _autoSetMoveOutQty.getValue();
}
public CsParameter getAutoSetMoveOutQtyCsElement() 
{
    return _autoSetMoveOutQty;
}
public void setAutoSetMoveOutQty(String value) 
{
   _autoSetMoveOutQty.setValue(value);
}



	private CsParameter _autoSetTrackInQty = initChildParameter("AutoSetTrackInQty", false);
	
public String getAutoSetTrackInQty() 
{
    return _autoSetTrackInQty.getValue();
}
public CsParameter getAutoSetTrackInQtyCsElement() 
{
    return _autoSetTrackInQty;
}
public void setAutoSetTrackInQty(String value) 
{
   _autoSetTrackInQty.setValue(value);
}



	private CsParameter _autoSetTrackOutQty = initChildParameter("AutoSetTrackOutQty", false);
	
public String getAutoSetTrackOutQty() 
{
    return _autoSetTrackOutQty.getValue();
}
public CsParameter getAutoSetTrackOutQtyCsElement() 
{
    return _autoSetTrackOutQty;
}
public void setAutoSetTrackOutQty(String value) 
{
   _autoSetTrackOutQty.setValue(value);
}



	private CsParameter _dataCollectionPresent = initChildParameter("DataCollectionPresent", false);
	
public String getDataCollectionPresent() 
{
    return _dataCollectionPresent.getValue();
}
public CsParameter getDataCollectionPresentCsElement() 
{
    return _dataCollectionPresent;
}
public void setDataCollectionPresent(String value) 
{
   _dataCollectionPresent.setValue(value);
}



	private CsParameter _isTest = initChildParameter("IsTest", false);
	
public String getIsTest() 
{
    return _isTest.getValue();
}
public CsParameter getIsTestCsElement() 
{
    return _isTest;
}
public void setIsTest(String value) 
{
   _isTest.setValue(value);
}



	private CsParameter _isWaferProcessing = initChildParameter("IsWaferProcessing", false);
	
public String getIsWaferProcessing() 
{
    return _isWaferProcessing.getValue();
}
public CsParameter getIsWaferProcessingCsElement() 
{
    return _isWaferProcessing;
}
public void setIsWaferProcessing(String value) 
{
   _isWaferProcessing.setValue(value);
}



	private CsParameter _maxTrackInQty = initChildParameter("MaxTrackInQty", false);
	
public String getMaxTrackInQty() 
{
    return _maxTrackInQty.getValue();
}
public CsParameter getMaxTrackInQtyCsElement() 
{
    return _maxTrackInQty;
}
public void setMaxTrackInQty(String value) 
{
   _maxTrackInQty.setValue(value);
}



	private CsParameter _maxTrackOutQty = initChildParameter("MaxTrackOutQty", false);
	
public String getMaxTrackOutQty() 
{
    return _maxTrackOutQty.getValue();
}
public CsParameter getMaxTrackOutQtyCsElement() 
{
    return _maxTrackOutQty;
}
public void setMaxTrackOutQty(String value) 
{
   _maxTrackOutQty.setValue(value);
}



	private CsParameter _moveOutQty = initChildParameter("MoveOutQty", false);
	
public String getMoveOutQty() 
{
    return _moveOutQty.getValue();
}
public CsParameter getMoveOutQtyCsElement() 
{
    return _moveOutQty;
}
public void setMoveOutQty(String value) 
{
   _moveOutQty.setValue(value);
}



	private CsParameter _samplingRejectQty = initChildParameter("SamplingRejectQty", false);
	
public String getSamplingRejectQty() 
{
    return _samplingRejectQty.getValue();
}
public CsParameter getSamplingRejectQtyCsElement() 
{
    return _samplingRejectQty;
}
public void setSamplingRejectQty(String value) 
{
   _samplingRejectQty.setValue(value);
}



	private CsParameter _samplingRequired = initChildParameter("SamplingRequired", false);
	
public String getSamplingRequired() 
{
    return _samplingRequired.getValue();
}
public CsParameter getSamplingRequiredCsElement() 
{
    return _samplingRequired;
}
public void setSamplingRequired(String value) 
{
   _samplingRequired.setValue(value);
}



	private CsParameter _samplingWIPDataExists = initChildParameter("SamplingWIPDataExists", false);
	
public String getSamplingWIPDataExists() 
{
    return _samplingWIPDataExists.getValue();
}
public CsParameter getSamplingWIPDataExistsCsElement() 
{
    return _samplingWIPDataExists;
}
public void setSamplingWIPDataExists(String value) 
{
   _samplingWIPDataExists.setValue(value);
}



	private CsParameter _selectionIdType = initChildParameter("SelectionIdType", false);
	
public String getSelectionIdType() 
{
    return _selectionIdType.getValue();
}
public CsParameter getSelectionIdTypeCsElement() 
{
    return _selectionIdType;
}
public void setSelectionIdType(String value) 
{
   _selectionIdType.setValue(value);
}



	private CsParameter _stepLogicName = initChildParameter("StepLogicName", false);
	
public String getStepLogicName() 
{
    return _stepLogicName.getValue();
}
public CsParameter getStepLogicNameCsElement() 
{
    return _stepLogicName;
}
public void setStepLogicName(String value) 
{
   _stepLogicName.setValue(value);
}



	private CsParameter _wIPDataExists = initChildParameter("WIPDataExists", false);
	
public String getWIPDataExists() 
{
    return _wIPDataExists.getValue();
}
public CsParameter getWIPDataExistsCsElement() 
{
    return _wIPDataExists;
}
public void setWIPDataExists(String value) 
{
   _wIPDataExists.setValue(value);
}



	private CsParameter _wIPFlagSelection = initChildParameter("WIPFlagSelection", false);
	
public String getWIPFlagSelection() 
{
    return _wIPFlagSelection.getValue();
}
public CsParameter getWIPFlagSelectionCsElement() 
{
    return _wIPFlagSelection;
}
public void setWIPFlagSelection(String value) 
{
   _wIPFlagSelection.setValue(value);
}



	private CsParameter _wIPInstruction = initChildParameter("WIPInstruction", false);
	
public String getWIPInstruction() 
{
    return _wIPInstruction.getValue();
}
public CsParameter getWIPInstructionCsElement() 
{
    return _wIPInstruction;
}
public void setWIPInstruction(String value) 
{
   _wIPInstruction.setValue(value);
}



	private CsParameter _wIPStatus = initChildParameter("WIPStatus", false);
	
public String getWIPStatus() 
{
    return _wIPStatus.getValue();
}
public CsParameter getWIPStatusCsElement() 
{
    return _wIPStatus;
}
public void setWIPStatus(String value) 
{
   _wIPStatus.setValue(value);
}



	private CsParameter _wIPYieldResult = initChildParameter("WIPYieldResult", false);
	
public String getWIPYieldResult() 
{
    return _wIPYieldResult.getValue();
}
public CsParameter getWIPYieldResultCsElement() 
{
    return _wIPYieldResult;
}
public void setWIPYieldResult(String value) 
{
   _wIPYieldResult.setValue(value);
}


    
    
    
	
	   
private RequiredActivities _requiredActivities = (RequiredActivities)addCsNode(new RequiredActivities());

public RequiredActivities getRequiredActivities() 
{
    return _requiredActivities;
}
public void setRequiredActivities(RequiredActivities value) 
{
   _requiredActivities=value;
}

	
	
public static class RequiredActivities extends CsNode
{   
    public RequiredActivities()
    {
        super("RequiredActivities");
    }
    
    public RequiredActivities(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _listItem = initChildParameter("__listItem", false);
	
public String getListItem() 
{
    return _listItem.getValue();
}
public CsParameter getListItemCsElement() 
{
    return _listItem;
}
public void setListItem(String value) 
{
   _listItem.setValue(value);
}


    
    
    
    

    
}

	
	   
private RequiredCheckSheet _requiredCheckSheet = (RequiredCheckSheet)addCsNode(new RequiredCheckSheet());

public RequiredCheckSheet getRequiredCheckSheet() 
{
    return _requiredCheckSheet;
}
public void setRequiredCheckSheet(RequiredCheckSheet value) 
{
   _requiredCheckSheet=value;
}

	
	
public static class RequiredCheckSheet extends CsNode
{   
    public RequiredCheckSheet()
    {
        super("RequiredCheckSheet");
    }
    
    public RequiredCheckSheet(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    
    
    
    
    

    
}

	
	   
private RequiredRecipe _requiredRecipe = (RequiredRecipe)addCsNode(new RequiredRecipe());

public RequiredRecipe getRequiredRecipe() 
{
    return _requiredRecipe;
}
public void setRequiredRecipe(RequiredRecipe value) 
{
   _requiredRecipe=value;
}

	
	
public static class RequiredRecipe extends CsNode
{   
    public RequiredRecipe()
    {
        super("RequiredRecipe");
    }
    
    public RequiredRecipe(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _rev = initChildParameter("__rev", false);
	
public String getRev() 
{
    return _rev.getValue();
}
public CsParameter getRevCsElement() 
{
    return _rev;
}
public void setRev(String value) 
{
   _rev.setValue(value);
}



	private CsParameter _useROR = initChildParameter("__useROR", false);
	
public String getUseROR() 
{
    return _useROR.getValue();
}
public CsParameter getUseRORCsElement() 
{
    return _useROR;
}
public void setUseROR(String value) 
{
   _useROR.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
    

    
}

	
	   
private ReservedEquipment _reservedEquipment = (ReservedEquipment)addCsNode(new ReservedEquipment());

public ReservedEquipment getReservedEquipment() 
{
    return _reservedEquipment;
}
public void setReservedEquipment(ReservedEquipment value) 
{
   _reservedEquipment=value;
}

	
	
public static class ReservedEquipment extends CsNode
{   
    public ReservedEquipment()
    {
        super("ReservedEquipment");
    }
    
    public ReservedEquipment(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    
    
    
    
    

    
}

    
	
	    
private CarriersSelection _carriersSelection = (CarriersSelection)addCsNodeList(new CarriersSelection());
public CarriersSelection getCarriersSelection() 
{
    return _carriersSelection;
}

	
	
public static class CarriersSelection implements CsSerializeable
{
      private List<CarriersSelectionItem> _carriersSelectionItems = new ArrayList<CarriersSelectionItem>();
    
      public Iterator<CarriersSelectionItem> getCarriersSelectionItems()
      {
          return _carriersSelectionItems.iterator();
      }
        
      public CarriersSelectionItem addCarriersSelectionItem()
      {
         CarriersSelectionItem item = new CarriersSelectionItem();
         _carriersSelectionItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "CarriersSelection";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<CarriersSelectionItem> listIterator = getCarriersSelectionItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addCarriersSelectionItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class CarriersSelectionItem extends CsNode
{   

    public CarriersSelectionItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}



	private CsParameter _cDOTypeId = initChildParameter("CDOTypeId", false);
	
public String getCDOTypeId() 
{
    return _cDOTypeId.getValue();
}
public CsParameter getCDOTypeIdCsElement() 
{
    return _cDOTypeId;
}
public void setCDOTypeId(String value) 
{
   _cDOTypeId.setValue(value);
}



	private CsParameter _exportImportKey = initChildParameter("ExportImportKey", false);
	
public String getExportImportKey() 
{
    return _exportImportKey.getValue();
}
public CsParameter getExportImportKeyCsElement() 
{
    return _exportImportKey;
}
public void setExportImportKey(String value) 
{
   _exportImportKey.setValue(value);
}



	private CsParameter _waferMapDetailsType = initChildParameter("WaferMapDetailsType", false);
	
public String getWaferMapDetailsType() 
{
    return _waferMapDetailsType.getValue();
}
public CsParameter getWaferMapDetailsTypeCsElement() 
{
    return _waferMapDetailsType;
}
public void setWaferMapDetailsType(String value) 
{
   _waferMapDetailsType.setValue(value);
}



	private CsParameter _waferMapDetails = initChildParameter("WaferMapDetails", false);
	
public String getWaferMapDetails() 
{
    return _waferMapDetails.getValue();
}
public CsParameter getWaferMapDetailsCsElement() 
{
    return _waferMapDetails;
}
public void setWaferMapDetails(String value) 
{
   _waferMapDetails.setValue(value);
}



	private CsParameter _lotWafersItem = initChildParameter("LotWafersItem", false);
	
public String getLotWafersItem() 
{
    return _lotWafersItem.getValue();
}
public CsParameter getLotWafersItemCsElement() 
{
    return _lotWafersItem;
}
public void setLotWafersItem(String value) 
{
   _lotWafersItem.setValue(value);
}



	private CsParameter _containerName = initChildParameter("ContainerName", false);
	
public String getContainerName() 
{
    return _containerName.getValue();
}
public CsParameter getContainerNameCsElement() 
{
    return _containerName;
}
public void setContainerName(String value) 
{
   _containerName.setValue(value);
}



	private CsParameter _carrier = initChildParameter("Carrier", false);
	
public String getCarrier() 
{
    return _carrier.getValue();
}
public CsParameter getCarrierCsElement() 
{
    return _carrier;
}
public void setCarrier(String value) 
{
   _carrier.setValue(value);
}


    
    
    
    

}
    
}

	
	    
private Containers _containers = (Containers)addCsNodeList(new Containers());
public Containers getContainers() 
{
    return _containers;
}

	
	
public static class Containers implements CsSerializeable
{
      private List<ContainersItem> _containersItems = new ArrayList<ContainersItem>();
    
      public Iterator<ContainersItem> getContainersItems()
      {
          return _containersItems.iterator();
      }
        
      public ContainersItem addContainersItem()
      {
         ContainersItem item = new ContainersItem();
         _containersItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "Containers";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<ContainersItem> listIterator = getContainersItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addContainersItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class ContainersItem extends CsNode
{   

    public ContainersItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    

	private CsParameter _level = initNameChildParameter("__level", false);
	
public String getLevel() 
{
    return _level.getValue();
}
public CsParameter getLevelCsElement() 
{
    return _level;
}
public void setLevel(String value) 
{
   _level.setValue(value);
}


    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Spec _spec = (Spec)addCsNode(new Spec());

public Spec getSpec() 
{
    return _spec;
}
public void setSpec(Spec value) 
{
   _spec=value;
}

	
	
public static class Spec extends CsNode
{   
    public Spec()
    {
        super("Spec");
    }
    
    public Spec(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _rev = initChildParameter("__rev", false);
	
public String getRev() 
{
    return _rev.getValue();
}
public CsParameter getRevCsElement() 
{
    return _rev;
}
public void setRev(String value) 
{
   _rev.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}



	private CsParameter _displayName = initChildParameter("DisplayName", false);
	
public String getDisplayName() 
{
    return _displayName.getValue();
}
public CsParameter getDisplayNameCsElement() 
{
    return _displayName;
}
public void setDisplayName(String value) 
{
   _displayName.setValue(value);
}



	private CsParameter _description = initChildParameter("Description", false);
	
public String getDescription() 
{
    return _description.getValue();
}
public CsParameter getDescriptionCsElement() 
{
    return _description;
}
public void setDescription(String value) 
{
   _description.setValue(value);
}


    
    
    
    

    
}

    

}
    
}

	
	    
private EquipmentSelection _equipmentSelection = (EquipmentSelection)addCsNodeList(new EquipmentSelection());
public EquipmentSelection getEquipmentSelection() 
{
    return _equipmentSelection;
}

	
	
public static class EquipmentSelection implements CsSerializeable
{
      private List<EquipmentSelectionItem> _equipmentSelectionItems = new ArrayList<EquipmentSelectionItem>();
    
      public Iterator<EquipmentSelectionItem> getEquipmentSelectionItems()
      {
          return _equipmentSelectionItems.iterator();
      }
        
      public EquipmentSelectionItem addEquipmentSelectionItem()
      {
         EquipmentSelectionItem item = new EquipmentSelectionItem();
         _equipmentSelectionItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "EquipmentSelection";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<EquipmentSelectionItem> listIterator = getEquipmentSelectionItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addEquipmentSelectionItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class EquipmentSelectionItem extends CsNode
{   

    public EquipmentSelectionItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
    

}
    
}

	
	    
private NextSteps _nextSteps = (NextSteps)addCsNodeList(new NextSteps());
public NextSteps getNextSteps() 
{
    return _nextSteps;
}

	
	
public static class NextSteps implements CsSerializeable
{
      private List<NextStepsItem> _nextStepsItems = new ArrayList<NextStepsItem>();
    
      public Iterator<NextStepsItem> getNextStepsItems()
      {
          return _nextStepsItems.iterator();
      }
        
      public NextStepsItem addNextStepsItem()
      {
         NextStepsItem item = new NextStepsItem();
         _nextStepsItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "NextSteps";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<NextStepsItem> listIterator = getNextStepsItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addNextStepsItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class NextStepsItem extends CsNode
{   

    public NextStepsItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Parent _parent = (Parent)addCsNode(new Parent());

public Parent getParent() 
{
    return _parent;
}
public void setParent(Parent value) 
{
   _parent=value;
}

	
	
public static class Parent extends CsNode
{   
    public Parent()
    {
        super("__parent");
    }
    
    public Parent(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _rev = initChildParameter("__rev", false);
	
public String getRev() 
{
    return _rev.getValue();
}
public CsParameter getRevCsElement() 
{
    return _rev;
}
public void setRev(String value) 
{
   _rev.setValue(value);
}



	private CsParameter _useROR = initChildParameter("__useROR", false);
	
public String getUseROR() 
{
    return _useROR.getValue();
}
public CsParameter getUseRORCsElement() 
{
    return _useROR;
}
public void setUseROR(String value) 
{
   _useROR.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
    

    
}

    

}
    
}

	
	    
private ProcessTypeSelection _processTypeSelection = (ProcessTypeSelection)addCsNodeList(new ProcessTypeSelection());
public ProcessTypeSelection getProcessTypeSelection() 
{
    return _processTypeSelection;
}

	
	
public static class ProcessTypeSelection implements CsSerializeable
{
      private List<ProcessTypeSelectionItem> _processTypeSelectionItems = new ArrayList<ProcessTypeSelectionItem>();
    
      public Iterator<ProcessTypeSelectionItem> getProcessTypeSelectionItems()
      {
          return _processTypeSelectionItems.iterator();
      }
        
      public ProcessTypeSelectionItem addProcessTypeSelectionItem()
      {
         ProcessTypeSelectionItem item = new ProcessTypeSelectionItem();
         _processTypeSelectionItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "ProcessTypeSelection";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<ProcessTypeSelectionItem> listIterator = getProcessTypeSelectionItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addProcessTypeSelectionItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class ProcessTypeSelectionItem extends CsNode
{   

    public ProcessTypeSelectionItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
    

}
    
}

	
	    
private WafersDetailsSelectionAll _wafersDetailsSelectionAll = (WafersDetailsSelectionAll)addCsNodeList(new WafersDetailsSelectionAll());
public WafersDetailsSelectionAll getWafersDetailsSelectionAll() 
{
    return _wafersDetailsSelectionAll;
}

	
	
public static class WafersDetailsSelectionAll implements CsSerializeable
{
      private List<WafersDetailsSelectionAllItem> _wafersDetailsSelectionAllItems = new ArrayList<WafersDetailsSelectionAllItem>();
    
      public Iterator<WafersDetailsSelectionAllItem> getWafersDetailsSelectionAllItems()
      {
          return _wafersDetailsSelectionAllItems.iterator();
      }
        
      public WafersDetailsSelectionAllItem addWafersDetailsSelectionAllItem()
      {
         WafersDetailsSelectionAllItem item = new WafersDetailsSelectionAllItem();
         _wafersDetailsSelectionAllItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "WafersDetailsSelectionAll";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<WafersDetailsSelectionAllItem> listIterator = getWafersDetailsSelectionAllItems();
        while(listIterator.hasNext())
        {
            listIterator.next().buildDom(xmlDoc, thisNode);
        }
        return thisNode;
    }
    
    @Override
    public void parseDom(Element parentNode)
    {
        NodeList childNodes = parentNode.getChildNodes();
        int length = childNodes.getLength();
        for (int index = 0; index < length; index++)
        {
            Node item = childNodes.item(index);
            if (item instanceof Element)
            {
                addWafersDetailsSelectionAllItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class WafersDetailsSelectionAllItem extends CsNode
{   

    public WafersDetailsSelectionAllItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}



	private CsParameter _cDOTypeId = initChildParameter("CDOTypeId", false);
	
public String getCDOTypeId() 
{
    return _cDOTypeId.getValue();
}
public CsParameter getCDOTypeIdCsElement() 
{
    return _cDOTypeId;
}
public void setCDOTypeId(String value) 
{
   _cDOTypeId.setValue(value);
}



	private CsParameter _exportImportKey = initChildParameter("ExportImportKey", false);
	
public String getExportImportKey() 
{
    return _exportImportKey.getValue();
}
public CsParameter getExportImportKeyCsElement() 
{
    return _exportImportKey;
}
public void setExportImportKey(String value) 
{
   _exportImportKey.setValue(value);
}



	private CsParameter _waferMapDetailsType = initChildParameter("WaferMapDetailsType", false);
	
public String getWaferMapDetailsType() 
{
    return _waferMapDetailsType.getValue();
}
public CsParameter getWaferMapDetailsTypeCsElement() 
{
    return _waferMapDetailsType;
}
public void setWaferMapDetailsType(String value) 
{
   _waferMapDetailsType.setValue(value);
}



	private CsParameter _waferBatchId = initChildParameter("WaferBatchId", false);
	
public String getWaferBatchId() 
{
    return _waferBatchId.getValue();
}
public CsParameter getWaferBatchIdCsElement() 
{
    return _waferBatchId;
}
public void setWaferBatchId(String value) 
{
   _waferBatchId.setValue(value);
}



	private CsParameter _waferNumber = initChildParameter("WaferNumber", false);
	
public String getWaferNumber() 
{
    return _waferNumber.getValue();
}
public CsParameter getWaferNumberCsElement() 
{
    return _waferNumber;
}
public void setWaferNumber(String value) 
{
   _waferNumber.setValue(value);
}



	private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", false);
	
public String getWaferScribeNumber() 
{
    return _waferScribeNumber.getValue();
}
public CsParameter getWaferScribeNumberCsElement() 
{
    return _waferScribeNumber;
}
public void setWaferScribeNumber(String value) 
{
   _waferScribeNumber.setValue(value);
}



	private CsParameter _waferSequence = initChildParameter("WaferSequence", false);
	
public String getWaferSequence() 
{
    return _waferSequence.getValue();
}
public CsParameter getWaferSequenceCsElement() 
{
    return _waferSequence;
}
public void setWaferSequence(String value) 
{
   _waferSequence.setValue(value);
}



	private CsParameter _goodQty = initChildParameter("GoodQty", false);
	
public String getGoodQty() 
{
    return _goodQty.getValue();
}
public CsParameter getGoodQtyCsElement() 
{
    return _goodQty;
}
public void setGoodQty(String value) 
{
   _goodQty.setValue(value);
}



	private CsParameter _nDPW = initChildParameter("NDPW", false);
	
public String getNDPW() 
{
    return _nDPW.getValue();
}
public CsParameter getNDPWCsElement() 
{
    return _nDPW;
}
public void setNDPW(String value) 
{
   _nDPW.setValue(value);
}



	private CsParameter _isBadWafer = initChildParameter("IsBadWafer", false);
	
public String getIsBadWafer() 
{
    return _isBadWafer.getValue();
}
public CsParameter getIsBadWaferCsElement() 
{
    return _isBadWafer;
}
public void setIsBadWafer(String value) 
{
   _isBadWafer.setValue(value);
}



	private CsParameter _yieldOffWafer = initChildParameter("YieldOffWafer", false);
	
public String getYieldOffWafer() 
{
    return _yieldOffWafer.getValue();
}
public CsParameter getYieldOffWaferCsElement() 
{
    return _yieldOffWafer;
}
public void setYieldOffWafer(String value) 
{
   _yieldOffWafer.setValue(value);
}



	private CsParameter _carrier = initChildParameter("Carrier", false);
	
public String getCarrier() 
{
    return _carrier.getValue();
}
public CsParameter getCarrierCsElement() 
{
    return _carrier;
}
public void setCarrier(String value) 
{
   _carrier.setValue(value);
}


    
    
    
	
	   
private Parent _parent = (Parent)addCsNode(new Parent());

public Parent getParent() 
{
    return _parent;
}
public void setParent(Parent value) 
{
   _parent=value;
}

	
	
public static class Parent extends CsNode
{   
    public Parent()
    {
        super("__parent");
    }
    
    public Parent(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
    

    
}

	
	   
private WaferMapDetails _waferMapDetails = (WaferMapDetails)addCsNode(new WaferMapDetails());

public WaferMapDetails getWaferMapDetails() 
{
    return _waferMapDetails;
}
public void setWaferMapDetails(WaferMapDetails value) 
{
   _waferMapDetails=value;
}

	
	
public static class WaferMapDetails extends CsNode
{   
    public WaferMapDetails()
    {
        super("WaferMapDetails");
    }
    
    public WaferMapDetails(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    
    
    
    
    

    
}

	
	   
private LotWafersItem _lotWafersItem = (LotWafersItem)addCsNode(new LotWafersItem());

public LotWafersItem getLotWafersItem() 
{
    return _lotWafersItem;
}
public void setLotWafersItem(LotWafersItem value) 
{
   _lotWafersItem=value;
}

	
	
public static class LotWafersItem extends CsNode
{   
    public LotWafersItem()
    {
        super("LotWafersItem");
    }
    
    public LotWafersItem(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}



	private CsParameter _chipGrade = initChildParameter("ChipGrade", false);
	
public String getChipGrade() 
{
    return _chipGrade.getValue();
}
public CsParameter getChipGradeCsElement() 
{
    return _chipGrade;
}
public void setChipGrade(String value) 
{
   _chipGrade.setValue(value);
}



	private CsParameter _dieSize = initChildParameter("DieSize", false);
	
public String getDieSize() 
{
    return _dieSize.getValue();
}
public CsParameter getDieSizeCsElement() 
{
    return _dieSize;
}
public void setDieSize(String value) 
{
   _dieSize.setValue(value);
}



	private CsParameter _ePIGrade = initChildParameter("EPIGrade", false);
	
public String getEPIGrade() 
{
    return _ePIGrade.getValue();
}
public CsParameter getEPIGradeCsElement() 
{
    return _ePIGrade;
}
public void setEPIGrade(String value) 
{
   _ePIGrade.setValue(value);
}



	private CsParameter _goodQty = initChildParameter("GoodQty", false);
	
public String getGoodQty() 
{
    return _goodQty.getValue();
}
public CsParameter getGoodQtyCsElement() 
{
    return _goodQty;
}
public void setGoodQty(String value) 
{
   _goodQty.setValue(value);
}



	private CsParameter _grade = initChildParameter("Grade", false);
	
public String getGrade() 
{
    return _grade.getValue();
}
public CsParameter getGradeCsElement() 
{
    return _grade;
}
public void setGrade(String value) 
{
   _grade.setValue(value);
}



	private CsParameter _isBadWafer = initChildParameter("IsBadWafer", false);
	
public String getIsBadWafer() 
{
    return _isBadWafer.getValue();
}
public CsParameter getIsBadWaferCsElement() 
{
    return _isBadWafer;
}
public void setIsBadWafer(String value) 
{
   _isBadWafer.setValue(value);
}



	private CsParameter _productionGrade = initChildParameter("ProductionGrade", false);
	
public String getProductionGrade() 
{
    return _productionGrade.getValue();
}
public CsParameter getProductionGradeCsElement() 
{
    return _productionGrade;
}
public void setProductionGrade(String value) 
{
   _productionGrade.setValue(value);
}



	private CsParameter _qty = initChildParameter("Qty", false);
	
public String getQty() 
{
    return _qty.getValue();
}
public CsParameter getQtyCsElement() 
{
    return _qty;
}
public void setQty(String value) 
{
   _qty.setValue(value);
}



	private CsParameter _requireDataCollection = initChildParameter("RequireDataCollection", false);
	
public String getRequireDataCollection() 
{
    return _requireDataCollection.getValue();
}
public CsParameter getRequireDataCollectionCsElement() 
{
    return _requireDataCollection;
}
public void setRequireDataCollection(String value) 
{
   _requireDataCollection.setValue(value);
}



	private CsParameter _requireTracking = initChildParameter("RequireTracking", false);
	
public String getRequireTracking() 
{
    return _requireTracking.getValue();
}
public CsParameter getRequireTrackingCsElement() 
{
    return _requireTracking;
}
public void setRequireTracking(String value) 
{
   _requireTracking.setValue(value);
}



	private CsParameter _waferNumber = initChildParameter("WaferNumber", false);
	
public String getWaferNumber() 
{
    return _waferNumber.getValue();
}
public CsParameter getWaferNumberCsElement() 
{
    return _waferNumber;
}
public void setWaferNumber(String value) 
{
   _waferNumber.setValue(value);
}



	private CsParameter _waferScribeNumber = initChildParameter("WaferScribeNumber", false);
	
public String getWaferScribeNumber() 
{
    return _waferScribeNumber.getValue();
}
public CsParameter getWaferScribeNumberCsElement() 
{
    return _waferScribeNumber;
}
public void setWaferScribeNumber(String value) 
{
   _waferScribeNumber.setValue(value);
}



	private CsParameter _waferSize = initChildParameter("WaferSize", false);
	
public String getWaferSize() 
{
    return _waferSize.getValue();
}
public CsParameter getWaferSizeCsElement() 
{
    return _waferSize;
}
public void setWaferSize(String value) 
{
   _waferSize.setValue(value);
}



	private CsParameter _waferThickness = initChildParameter("WaferThickness", false);
	
public String getWaferThickness() 
{
    return _waferThickness.getValue();
}
public CsParameter getWaferThicknessCsElement() 
{
    return _waferThickness;
}
public void setWaferThickness(String value) 
{
   _waferThickness.setValue(value);
}



	private CsParameter _yieldOffWafer = initChildParameter("YieldOffWafer", false);
	
public String getYieldOffWafer() 
{
    return _yieldOffWafer.getValue();
}
public CsParameter getYieldOffWaferCsElement() 
{
    return _yieldOffWafer;
}
public void setYieldOffWafer(String value) 
{
   _yieldOffWafer.setValue(value);
}


    
    
    
	
	   
private Parent _parent = (Parent)addCsNode(new Parent());

public Parent getParent() 
{
    return _parent;
}
public void setParent(Parent value) 
{
   _parent=value;
}

	
	
public static class Parent extends CsNode
{   
    public Parent()
    {
        super("__parent");
    }
    
    public Parent(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Level _level = (Level)addCsNode(new Level());

public Level getLevel() 
{
    return _level;
}
public void setLevel(Level value) 
{
   _level=value;
}

	
	
public static class Level extends CsNode
{   
    public Level()
    {
        super("__level");
    }
    
    public Level(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}


    
    
    
    

    
}

    

    
}

    

    
}

	
	   
private Container _container = (Container)addCsNode(new Container());

public Container getContainer() 
{
    return _container;
}
public void setContainer(Container value) 
{
   _container=value;
}

	
	
public static class Container extends CsNode
{   
    public Container()
    {
        super("Container");
    }
    
    public Container(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Level _level = (Level)addCsNode(new Level());

public Level getLevel() 
{
    return _level;
}
public void setLevel(Level value) 
{
   _level=value;
}

	
	
public static class Level extends CsNode
{   
    public Level()
    {
        super("__level");
    }
    
    public Level(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}


    
    
    
    

    
}

    

    
}

	
	   
private WIPEquipmentWafersItem _wIPEquipmentWafersItem = (WIPEquipmentWafersItem)addCsNode(new WIPEquipmentWafersItem());

public WIPEquipmentWafersItem getWIPEquipmentWafersItem() 
{
    return _wIPEquipmentWafersItem;
}
public void setWIPEquipmentWafersItem(WIPEquipmentWafersItem value) 
{
   _wIPEquipmentWafersItem=value;
}

	
	
public static class WIPEquipmentWafersItem extends CsNode
{   
    public WIPEquipmentWafersItem()
    {
        super("WIPEquipmentWafersItem");
    }
    
    public WIPEquipmentWafersItem(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    
    
    
    
    

    
}

	
	   
private WIPLotDetailsWafersItem _wIPLotDetailsWafersItem = (WIPLotDetailsWafersItem)addCsNode(new WIPLotDetailsWafersItem());

public WIPLotDetailsWafersItem getWIPLotDetailsWafersItem() 
{
    return _wIPLotDetailsWafersItem;
}
public void setWIPLotDetailsWafersItem(WIPLotDetailsWafersItem value) 
{
   _wIPLotDetailsWafersItem=value;
}

	
	
public static class WIPLotDetailsWafersItem extends CsNode
{   
    public WIPLotDetailsWafersItem()
    {
        super("WIPLotDetailsWafersItem");
    }
    
    public WIPLotDetailsWafersItem(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Parent _parent = (Parent)addCsNode(new Parent());

public Parent getParent() 
{
    return _parent;
}
public void setParent(Parent value) 
{
   _parent=value;
}

	
	
public static class Parent extends CsNode
{   
    public Parent()
    {
        super("__parent");
    }
    
    public Parent(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}



	private CsParameter _id = initChildParameter("__Id", false);
	
public String getId() 
{
    return _id.getValue();
}
public CsParameter getIdCsElement() 
{
    return _id;
}
public void setId(String value) 
{
   _id.setValue(value);
}


    
    
    
	
	   
private Level _level = (Level)addCsNode(new Level());

public Level getLevel() 
{
    return _level;
}
public void setLevel(Level value) 
{
   _level=value;
}

	
	
public static class Level extends CsNode
{   
    public Level()
    {
        super("__level");
    }
    
    public Level(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _name = initChildParameter("__name", false);
	
public String getName() 
{
    return _name.getValue();
}
public CsParameter getNameCsElement() 
{
    return _name;
}
public void setName(String value) 
{
   _name.setValue(value);
}


    
    
    
    

    
}

    

    
}

    

    
}

    

}
    
}


} 
	    
	    /**
		 * Sets the exception data 
		 * @param errorCode to set
		 * @param description to set
		 * @return CsExceptionData
		 */
		public final CsExceptionData setExceptionData(String errorCode, String description)
		{
		    CsExceptionData origExceptionData = getExceptionData();
			CsExceptionData exceptionData = setException(errorCode, description);
		    if (origExceptionData == null)
		    {
		        getResponseData().addCsNode(exceptionData);
		    }
		    return exceptionData;
		}
    

    public WIPMainResponseDto() 
    {
        super("__service");
        setServiceType("WIPMain");
    }
    

    protected void buildDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        buildDom(xmlDoc, xmlRoot);
    }

    protected void parseDom(Document xmlDoc)
    {
        Element xmlRoot = xmlDoc.getDocumentElement();
        parseDom(xmlRoot);
    }


}
