
package de.znt.camstar.custom.service.dto;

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

public abstract class QueryLotModifyWafersResponseDto 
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



	private CsParameter _qty2 = initChildParameter("Qty2", false);
	
public String getQty2() 
{
    return _qty2.getValue();
}
public CsParameter getQty2CsElement() 
{
    return _qty2;
}
public void setQty2(String value) 
{
   _qty2.setValue(value);
}


    
    
    
	
	   
private SelectionContainer _selectionContainer = (SelectionContainer)addCsNode(new SelectionContainer());

public SelectionContainer getSelectionContainer() 
{
    return _selectionContainer;
}
public void setSelectionContainer(SelectionContainer value) 
{
   _selectionContainer=value;
}

	
	
public static class SelectionContainer extends CsNode
{   
    public SelectionContainer()
    {
        super("SelectionContainer");
    }
    
    public SelectionContainer(CsNode node)
    {
        super(node);
    }
    
    
	    
    

	private CsParameter _level = initNameChildParameter("__level", true);
	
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


    
    

	private CsParameter _name = initChildParameter("__name", true);
	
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



	private CsParameter _id = initChildParameter("__Id", true);
	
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

    
	
	    
private LotWafers _lotWafers = (LotWafers)addCsNodeList(new LotWafers());
public LotWafers getLotWafers() 
{
    return _lotWafers;
}

	
	
public static class LotWafers implements CsSerializeable
{
      private List<LotWafersItem> _lotWafersItems = new ArrayList<LotWafersItem>();
    
      public Iterator<LotWafersItem> getLotWafersItems()
      {
          return _lotWafersItems.iterator();
      }
        
      public LotWafersItem addLotWafersItem()
      {
         LotWafersItem item = new LotWafersItem();
         _lotWafersItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "LotWafers";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<LotWafersItem> listIterator = getLotWafersItems();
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
                addLotWafersItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class LotWafersItem extends CsNode
{   

    public LotWafersItem()
    {
        
            super("LotWafers");
        
        
        
    }
    
    
    
    
    

	private CsParameter _id = initChildParameter("__Id", true);
	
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



	private CsParameter _brightness = initChildParameter("Brightness", false);
	
public String getBrightness() 
{
    return _brightness.getValue();
}
public CsParameter getBrightnessCsElement() 
{
    return _brightness;
}
public void setBrightness(String value) 
{
   _brightness.setValue(value);
}



	private CsParameter _brokenPieces = initChildParameter("BrokenPieces", false);
	
public String getBrokenPieces() 
{
    return _brokenPieces.getValue();
}
public CsParameter getBrokenPiecesCsElement() 
{
    return _brokenPieces;
}
public void setBrokenPieces(String value) 
{
   _brokenPieces.setValue(value);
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



	private CsParameter _color = initChildParameter("Color", false);
	
public String getColor() 
{
    return _color.getValue();
}
public CsParameter getColorCsElement() 
{
    return _color;
}
public void setColor(String value) 
{
   _color.setValue(value);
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



	private CsParameter _filmId = initChildParameter("FilmId", false);
	
public String getFilmId() 
{
    return _filmId.getValue();
}
public CsParameter getFilmIdCsElement() 
{
    return _filmId;
}
public void setFilmId(String value) 
{
   _filmId.setValue(value);
}



	private CsParameter _flux = initChildParameter("Flux", false);
	
public String getFlux() 
{
    return _flux.getValue();
}
public CsParameter getFluxCsElement() 
{
    return _flux;
}
public void setFlux(String value) 
{
   _flux.setValue(value);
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



	private CsParameter _oxideThickness = initChildParameter("OxideThickness", false);
	
public String getOxideThickness() 
{
    return _oxideThickness.getValue();
}
public CsParameter getOxideThicknessCsElement() 
{
    return _oxideThickness;
}
public void setOxideThickness(String value) 
{
   _oxideThickness.setValue(value);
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



	private CsParameter _resortNoteCode = initChildParameter("ResortNoteCode", false);
	
public String getResortNoteCode() 
{
    return _resortNoteCode.getValue();
}
public CsParameter getResortNoteCodeCsElement() 
{
    return _resortNoteCode;
}
public void setResortNoteCode(String value) 
{
   _resortNoteCode.setValue(value);
}



	private CsParameter _sortComments = initChildParameter("SortComments", false);
	
public String getSortComments() 
{
    return _sortComments.getValue();
}
public CsParameter getSortCommentsCsElement() 
{
    return _sortComments;
}
public void setSortComments(String value) 
{
   _sortComments.setValue(value);
}



	private CsParameter _sortEquipment = initChildParameter("SortEquipment", false);
	
public String getSortEquipment() 
{
    return _sortEquipment.getValue();
}
public CsParameter getSortEquipmentCsElement() 
{
    return _sortEquipment;
}
public void setSortEquipment(String value) 
{
   _sortEquipment.setValue(value);
}



	private CsParameter _sortIQCComments = initChildParameter("SortIQCComments", false);
	
public String getSortIQCComments() 
{
    return _sortIQCComments.getValue();
}
public CsParameter getSortIQCCommentsCsElement() 
{
    return _sortIQCComments;
}
public void setSortIQCComments(String value) 
{
   _sortIQCComments.setValue(value);
}



	private CsParameter _sortIQCResult = initChildParameter("SortIQCResult", false);
	
public String getSortIQCResult() 
{
    return _sortIQCResult.getValue();
}
public CsParameter getSortIQCResultCsElement() 
{
    return _sortIQCResult;
}
public void setSortIQCResult(String value) 
{
   _sortIQCResult.setValue(value);
}



	private CsParameter _sortNoteCode = initChildParameter("SortNoteCode", false);
	
public String getSortNoteCode() 
{
    return _sortNoteCode.getValue();
}
public CsParameter getSortNoteCodeCsElement() 
{
    return _sortNoteCode;
}
public void setSortNoteCode(String value) 
{
   _sortNoteCode.setValue(value);
}



	private CsParameter _sortSQAComments = initChildParameter("SortSQAComments", false);
	
public String getSortSQAComments() 
{
    return _sortSQAComments.getValue();
}
public CsParameter getSortSQACommentsCsElement() 
{
    return _sortSQAComments;
}
public void setSortSQAComments(String value) 
{
   _sortSQAComments.setValue(value);
}



	private CsParameter _sortSQAResult = initChildParameter("SortSQAResult", false);
	
public String getSortSQAResult() 
{
    return _sortSQAResult.getValue();
}
public CsParameter getSortSQAResultCsElement() 
{
    return _sortSQAResult;
}
public void setSortSQAResult(String value) 
{
   _sortSQAResult.setValue(value);
}



	private CsParameter _tICarrier = initChildParameter("TI_Carrier", false);
	
public String getTICarrier() 
{
    return _tICarrier.getValue();
}
public CsParameter getTICarrierCsElement() 
{
    return _tICarrier;
}
public void setTICarrier(String value) 
{
   _tICarrier.setValue(value);
}



	private CsParameter _tIDefectQty = initChildParameter("TI_DefectQty", false);
	
public String getTIDefectQty() 
{
    return _tIDefectQty.getValue();
}
public CsParameter getTIDefectQtyCsElement() 
{
    return _tIDefectQty;
}
public void setTIDefectQty(String value) 
{
   _tIDefectQty.setValue(value);
}



	private CsParameter _tIDummyQty = initChildParameter("TI_DummyQty", false);
	
public String getTIDummyQty() 
{
    return _tIDummyQty.getValue();
}
public CsParameter getTIDummyQtyCsElement() 
{
    return _tIDummyQty;
}
public void setTIDummyQty(String value) 
{
   _tIDummyQty.setValue(value);
}



	private CsParameter _tIProposedWfrScribeNum = initChildParameter("TI_ProposedWfrScribeNum", false);
	
public String getTIProposedWfrScribeNum() 
{
    return _tIProposedWfrScribeNum.getValue();
}
public CsParameter getTIProposedWfrScribeNumCsElement() 
{
    return _tIProposedWfrScribeNum;
}
public void setTIProposedWfrScribeNum(String value) 
{
   _tIProposedWfrScribeNum.setValue(value);
}



	private CsParameter _tIRequireXRay = initChildParameter("TI_RequireXRay", false);
	
public String getTIRequireXRay() 
{
    return _tIRequireXRay.getValue();
}
public CsParameter getTIRequireXRayCsElement() 
{
    return _tIRequireXRay;
}
public void setTIRequireXRay(String value) 
{
   _tIRequireXRay.setValue(value);
}

private CsParameter _tILaserMarkMapDownloaded = initChildParameter("TI_LaserMarkMapDownloaded", false);

public String getLaserMarkMapDownloaded() {
    return _tILaserMarkMapDownloaded.getValue();
}

public CsParameter getLaserMarkMapDownloadedCsElement() {
    return _tILaserMarkMapDownloaded;
}

public void setLaserMarkMapDownloaded(String value) {
    _tILaserMarkMapDownloaded.setValue(value);
}

private CsParameter _tIAviMapDownloaded = initChildParameter("TI_AVIMapDownloaded", false);

public String getAviMapDownloaded() {
    return _tIAviMapDownloaded.getValue();
}

public CsParameter getAviMapDownloadedCsElement() {
    return _tIAviMapDownloaded;
}

public void setAviMapDownloaded(String value) {
    _tIAviMapDownloaded.setValue(value);
}

	private CsParameter _tIWaferIdentified = initChildParameter("TI_WaferIdentified", false);
	
public String getTIWaferIdentified() 
{
    return _tIWaferIdentified.getValue();
}
public CsParameter getTIWaferIdentifiedCsElement() 
{
    return _tIWaferIdentified;
}
public void setTIWaferIdentified(String value) 
{
   _tIWaferIdentified.setValue(value);
}



	private CsParameter _txnTimestamp = initChildParameter("TxnTimestamp", false);
	
public String getTxnTimestamp() 
{
    return _txnTimestamp.getValue();
}
public CsParameter getTxnTimestampCsElement() 
{
    return _txnTimestamp;
}
public void setTxnTimestamp(String value) 
{
   _txnTimestamp.setValue(value);
}



	private CsParameter _username = initChildParameter("Username", false);
	
public String getUsername() 
{
    return _username.getValue();
}
public CsParameter getUsernameCsElement() 
{
    return _username;
}
public void setUsername(String value) 
{
   _username.setValue(value);
}



	private CsParameter _vendorLotNumber = initChildParameter("VendorLotNumber", false);
	
public String getVendorLotNumber() 
{
    return _vendorLotNumber.getValue();
}
public CsParameter getVendorLotNumberCsElement() 
{
    return _vendorLotNumber;
}
public void setVendorLotNumber(String value) 
{
   _vendorLotNumber.setValue(value);
}



	private CsParameter _vendorName = initChildParameter("VendorName", false);
	
public String getVendorName() 
{
    return _vendorName.getValue();
}
public CsParameter getVendorNameCsElement() 
{
    return _vendorName;
}
public void setVendorName(String value) 
{
   _vendorName.setValue(value);
}



	private CsParameter _vF = initChildParameter("VF", false);
	
public String getVF() 
{
    return _vF.getValue();
}
public CsParameter getVFCsElement() 
{
    return _vF;
}
public void setVF(String value) 
{
   _vF.setValue(value);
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



	private CsParameter _waferProduct = initChildParameter("WaferProduct", false);
	
public String getWaferProduct() 
{
    return _waferProduct.getValue();
}
public CsParameter getWaferProductCsElement() 
{
    return _waferProduct;
}
public void setWaferProduct(String value) 
{
   _waferProduct.setValue(value);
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



	private CsParameter _tILASTEQUIPMENT = initChildParameter("TI_LAST_EQUIPMENT", false);
	
public String getTILASTEQUIPMENT() 
{
    return _tILASTEQUIPMENT.getValue();
}
public CsParameter getTILASTEQUIPMENTCsElement() 
{
    return _tILASTEQUIPMENT;
}
public void setTILASTEQUIPMENT(String value) 
{
   _tILASTEQUIPMENT.setValue(value);
}



	private CsParameter _tIPreviousWeight = initChildParameter("TI_PreviousWeight", false);
	
public String getTIPreviousWeight() 
{
    return _tIPreviousWeight.getValue();
}
public CsParameter getTIPreviousWeightCsElement() 
{
    return _tIPreviousWeight;
}
public void setTIPreviousWeight(String value) 
{
   _tIPreviousWeight.setValue(value);
}



	private CsParameter _tICurrentWeight = initChildParameter("TI_CurrentWeight", false);
	
public String getTICurrentWeight() 
{
    return _tICurrentWeight.getValue();
}
public CsParameter getTICurrentWeightCsElement() 
{
    return _tICurrentWeight;
}
public void setTICurrentWeight(String value) 
{
   _tICurrentWeight.setValue(value);
}



	private CsParameter _tICUPLATINGAMPMIN = initChildParameter("TI_CU_PLATING_AMPMIN", false);
	
public String getTICUPLATINGAMPMIN() 
{
    return _tICUPLATINGAMPMIN.getValue();
}
public CsParameter getTICUPLATINGAMPMINCsElement() 
{
    return _tICUPLATINGAMPMIN;
}
public void setTICUPLATINGAMPMIN(String value) 
{
   _tICUPLATINGAMPMIN.setValue(value);
}



	private CsParameter _tIIQCResult = initChildParameter("TI_IQCResult", false);
	
public String getTIIQCResult() 
{
    return _tIIQCResult.getValue();
}
public CsParameter getTIIQCResultCsElement() 
{
    return _tIIQCResult;
}
public void setTIIQCResult(String value) 
{
   _tIIQCResult.setValue(value);
}



	private CsParameter _tIIsSelected = initChildParameter("TI_IsSelected", false);
	
public String getTIIsSelected() 
{
    return _tIIsSelected.getValue();
}
public CsParameter getTIIsSelectedCsElement() 
{
    return _tIIsSelected;
}
public void setTIIsSelected(String value) 
{
   _tIIsSelected.setValue(value);
}



	private CsParameter _tILASTAVIGOODBINQTY = initChildParameter("TI_LAST_AVIGOODBINQTY", false);
	
public String getTILASTAVIGOODBINQTY() 
{
    return _tILASTAVIGOODBINQTY.getValue();
}
public CsParameter getTILASTAVIGOODBINQTYCsElement() 
{
    return _tILASTAVIGOODBINQTY;
}
public void setTILASTAVIGOODBINQTY(String value) 
{
   _tILASTAVIGOODBINQTY.setValue(value);
}



	private CsParameter _tISurveillanceMaxCount = initChildParameter("TI_SurveillanceMaxCount", false);
	
public String getTISurveillanceMaxCount() 
{
    return _tISurveillanceMaxCount.getValue();
}
public CsParameter getTISurveillanceMaxCountCsElement() 
{
    return _tISurveillanceMaxCount;
}
public void setTISurveillanceMaxCount(String value) 
{
   _tISurveillanceMaxCount.setValue(value);
}


    
    
    
	
	   
private Parent _parent = null;

public Parent initParent() 
{
    if(_parent == null)
    {
        _parent = new Parent(initChildNode("__parent"));
    }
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
    

    public QueryLotModifyWafersResponseDto() 
    {
        super("__service");
        setServiceType("LotModifyWafers");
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
