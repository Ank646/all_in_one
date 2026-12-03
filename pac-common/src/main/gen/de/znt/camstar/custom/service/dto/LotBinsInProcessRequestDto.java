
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


import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsRequest;
import de.znt.camstar.dto.base.CsSerializeable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


public abstract class LotBinsInProcessRequestDto<T extends LotBinsInProcessResponseDto>
    extends CsRequest<T>
{
    
    	
		    
private InputData _inputData = (InputData)addCsNode(new InputData());

public InputData getInputData() 
{
    return _inputData;
}
public void setInputData(InputData value) 
{
   _inputData=value;
}

		 	
public static class InputData extends CsNode
{   
    public InputData()
    {
        super("__inputData");
    }
    public InputData(CsNode node)
    {
        super(node);
    }
    
	 		
    
    
    
    

	private CsParameter _tIUnitLossQty = initChildParameter("TI_UnitLossQty", true);
	
public String getTIUnitLossQty() 
{
    return _tIUnitLossQty.getValue();
}
public CsParameter getTIUnitLossQtyCsElement() 
{
    return _tIUnitLossQty;
}
public void setTIUnitLossQty(String value) 
{
   _tIUnitLossQty.setValue(value);
}



	private CsParameter _tIUnprocessedQty = initChildParameter("TI_UnprocessedQty", true);
	
public String getTIUnprocessedQty() 
{
    return _tIUnprocessedQty.getValue();
}
public CsParameter getTIUnprocessedQtyCsElement() 
{
    return _tIUnprocessedQty;
}
public void setTIUnprocessedQty(String value) 
{
   _tIUnprocessedQty.setValue(value);
}



	private CsParameter _tIResidueLot = initChildParameter("TI_ResidueLot", true);
	
public String getTIResidueLot() 
{
    return _tIResidueLot.getValue();
}
public CsParameter getTIResidueLotCsElement() 
{
    return _tIResidueLot;
}
public void setTIResidueLot(String value) 
{
   _tIResidueLot.setValue(value);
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


    
    
    
    

    
}

	
	   
private Equipment _equipment = null;

public Equipment initEquipment() 
{
    if(_equipment == null)
    {
        _equipment = new Equipment(initChildNode("Equipment"));
    }
    return _equipment;
}
public void setEquipment(Equipment value) 
{
   _equipment=value;
}

	
	
public static class Equipment extends CsNode
{   
    public Equipment()
    {
        super("Equipment");
    }
    
    public Equipment(CsNode node)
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

	
	   
private ProcessType _processType = null;

public ProcessType initProcessType() 
{
    if(_processType == null)
    {
        _processType = new ProcessType(initChildNode("ProcessType"));
    }
    return _processType;
}
public void setProcessType(ProcessType value) 
{
   _processType=value;
}

	
	
public static class ProcessType extends CsNode
{   
    public ProcessType()
    {
        super("ProcessType");
    }
    
    public ProcessType(CsNode node)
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

    
	
	    
private Details _details = null;
public Details initDetails() 
{
    if(_details == null)
    {
        _details = (Details)addCsNodeList(new Details());
    }
    return _details;
}

	
	
public static class Details implements CsSerializeable
{
      private List<DetailsItem> _detailsItems = new ArrayList<DetailsItem>();
    
      public Iterator<DetailsItem> getDetailsItems()
      {
          return _detailsItems.iterator();
      }
        
      public DetailsItem addDetailsItem()
      {
         DetailsItem item = new DetailsItem();
         _detailsItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "Details";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<DetailsItem> listIterator = getDetailsItems();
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
                addDetailsItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class DetailsItem extends CsNode
{   

    public DetailsItem()
    {
        
            super("__listItem");
        
        
        
    }
    
    
    
    
    

	private CsParameter _bin = initChildParameter("Bin", true);
	
public String getBin() 
{
    return _bin.getValue();
}
public CsParameter getBinCsElement() 
{
    return _bin;
}
public void setBin(String value) 
{
   _bin.setValue(value);
}



	private CsParameter _binCategory = initChildParameter("BinCategory", true);
	
public String getBinCategory() 
{
    return _binCategory.getValue();
}
public CsParameter getBinCategoryCsElement() 
{
    return _binCategory;
}
public void setBinCategory(String value) 
{
   _binCategory.setValue(value);
}



	private CsParameter _binComment = initChildParameter("BinComment", true);
	
public String getBinComment() 
{
    return _binComment.getValue();
}
public CsParameter getBinCommentCsElement() 
{
    return _binComment;
}
public void setBinComment(String value) 
{
   _binComment.setValue(value);
}



	private CsParameter _binLotId = initChildParameter("BinLotId", true);
	
public String getBinLotId() 
{
    return _binLotId.getValue();
}
public CsParameter getBinLotIdCsElement() 
{
    return _binLotId;
}
public void setBinLotId(String value) 
{
   _binLotId.setValue(value);
}



	private CsParameter _binQty = initChildParameter("BinQty", true);
	
public String getBinQty() 
{
    return _binQty.getValue();
}
public CsParameter getBinQtyCsElement() 
{
    return _binQty;
}
public void setBinQty(String value) 
{
   _binQty.setValue(value);
}


    
    
    
	
	   
private BinProduct _binProduct = null;

public BinProduct initBinProduct() 
{
    if(_binProduct == null)
    {
        _binProduct = new BinProduct(initChildNode("BinProduct"));
    }
    return _binProduct;
}
public void setBinProduct(BinProduct value) 
{
   _binProduct=value;
}

	
	
public static class BinProduct extends CsNode
{   
    public BinProduct()
    {
        super("BinProduct");
    }
    
    public BinProduct(CsNode node)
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


    
    
    
    

    
}

    

}
    
}


}  
    	
    
 
      
    	
    	
    
    
    
	    
private Execute _execute = (Execute)addCsNode(new Execute());

public Execute getExecute() 
{
    return _execute;
}
public void setExecute(Execute value) 
{
   _execute=value;
}
    
	    
public static class Execute extends CsNode
{   
    public Execute()
    {
        super("__execute");
    }
    public Execute(CsNode node)
    {
        super(node);
    }
    
	    
    
    
    
    
    
    
    
    

}    
    

    
	    
private RequestData _requestData = (RequestData)addCsNode(new RequestData());

public RequestData getRequestData() 
{
    return _requestData;
}
public void setRequestData(RequestData value) 
{
   _requestData=value;
}

  	    
public static class RequestData extends CsNode
{   
    public RequestData()
    {
        super("__requestData");
    }
    public RequestData(CsNode node)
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



	private CsParameter _container = initChildParameter("Container", true);
	
public String getContainer() 
{
    return _container.getValue();
}
public CsParameter getContainerCsElement() 
{
    return _container;
}
public void setContainer(String value) 
{
   _container.setValue(value);
}



	private CsParameter _tIUnitLossQty = initChildParameter("TI_UnitLossQty", true);
	
public String getTIUnitLossQty() 
{
    return _tIUnitLossQty.getValue();
}
public CsParameter getTIUnitLossQtyCsElement() 
{
    return _tIUnitLossQty;
}
public void setTIUnitLossQty(String value) 
{
   _tIUnitLossQty.setValue(value);
}



	private CsParameter _tIUnprocessedQty = initChildParameter("TI_UnprocessedQty", true);
	
public String getTIUnprocessedQty() 
{
    return _tIUnprocessedQty.getValue();
}
public CsParameter getTIUnprocessedQtyCsElement() 
{
    return _tIUnprocessedQty;
}
public void setTIUnprocessedQty(String value) 
{
   _tIUnprocessedQty.setValue(value);
}


    
    
    
	
	   
private BinsSelection _binsSelection = null;

public BinsSelection initBinsSelection() 
{
    if(_binsSelection == null)
    {
        _binsSelection = new BinsSelection(initChildNode("BinsSelection"));
    }
    return _binsSelection;
}
public void setBinsSelection(BinsSelection value) 
{
   _binsSelection=value;
}

	
	
public static class BinsSelection extends CsNode
{   
    public BinsSelection()
    {
        super("BinsSelection");
    }
    
    public BinsSelection(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _bin = initChildParameter("Bin", false);
	
public String getBin() 
{
    return _bin.getValue();
}
public CsParameter getBinCsElement() 
{
    return _bin;
}
public void setBin(String value) 
{
   _bin.setValue(value);
}



	private CsParameter _binCategory = initChildParameter("BinCategory", false);
	
public String getBinCategory() 
{
    return _binCategory.getValue();
}
public CsParameter getBinCategoryCsElement() 
{
    return _binCategory;
}
public void setBinCategory(String value) 
{
   _binCategory.setValue(value);
}



	private CsParameter _binProduct = initChildParameter("BinProduct", false);
	
public String getBinProduct() 
{
    return _binProduct.getValue();
}
public CsParameter getBinProductCsElement() 
{
    return _binProduct;
}
public void setBinProduct(String value) 
{
   _binProduct.setValue(value);
}



	private CsParameter _tIRejectType = initChildParameter("TI_RejectType", false);
	
public String getTIRejectType() 
{
    return _tIRejectType.getValue();
}
public CsParameter getTIRejectTypeCsElement() 
{
    return _tIRejectType;
}
public void setTIRejectType(String value) 
{
   _tIRejectType.setValue(value);
}


    
    
    
    

    
}

	
	   
private CurrentDetails _currentDetails = null;

public CurrentDetails initCurrentDetails() 
{
    if(_currentDetails == null)
    {
        _currentDetails = new CurrentDetails(initChildNode("CurrentDetails"));
    }
    return _currentDetails;
}
public void setCurrentDetails(CurrentDetails value) 
{
   _currentDetails=value;
}

	
	
public static class CurrentDetails extends CsNode
{   
    public CurrentDetails()
    {
        super("CurrentDetails");
    }
    
    public CurrentDetails(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _bin = initChildParameter("Bin", false);
	
public String getBin() 
{
    return _bin.getValue();
}
public CsParameter getBinCsElement() 
{
    return _bin;
}
public void setBin(String value) 
{
   _bin.setValue(value);
}



	private CsParameter _binCategory = initChildParameter("BinCategory", false);
	
public String getBinCategory() 
{
    return _binCategory.getValue();
}
public CsParameter getBinCategoryCsElement() 
{
    return _binCategory;
}
public void setBinCategory(String value) 
{
   _binCategory.setValue(value);
}



	private CsParameter _binComment = initChildParameter("BinComment", false);
	
public String getBinComment() 
{
    return _binComment.getValue();
}
public CsParameter getBinCommentCsElement() 
{
    return _binComment;
}
public void setBinComment(String value) 
{
   _binComment.setValue(value);
}



	private CsParameter _binLotId = initChildParameter("BinLotId", false);
	
public String getBinLotId() 
{
    return _binLotId.getValue();
}
public CsParameter getBinLotIdCsElement() 
{
    return _binLotId;
}
public void setBinLotId(String value) 
{
   _binLotId.setValue(value);
}



	private CsParameter _binProduct = initChildParameter("BinProduct", false);
	
public String getBinProduct() 
{
    return _binProduct.getValue();
}
public CsParameter getBinProductCsElement() 
{
    return _binProduct;
}
public void setBinProduct(String value) 
{
   _binProduct.setValue(value);
}



	private CsParameter _binQty = initChildParameter("BinQty", false);
	
public String getBinQty() 
{
    return _binQty.getValue();
}
public CsParameter getBinQtyCsElement() 
{
    return _binQty;
}
public void setBinQty(String value) 
{
   _binQty.setValue(value);
}



	private CsParameter _subProduct = initChildParameter("SubProduct", false);
	
public String getSubProduct() 
{
    return _subProduct.getValue();
}
public CsParameter getSubProductCsElement() 
{
    return _subProduct;
}
public void setSubProduct(String value) 
{
   _subProduct.setValue(value);
}



	private CsParameter _tIRejectType = initChildParameter("TI_RejectType", false);
	
public String getTIRejectType() 
{
    return _tIRejectType.getValue();
}
public CsParameter getTIRejectTypeCsElement() 
{
    return _tIRejectType;
}
public void setTIRejectType(String value) 
{
   _tIRejectType.setValue(value);
}



	private CsParameter _toWaferScribeNumber = initChildParameter("ToWaferScribeNumber", false);
	
public String getToWaferScribeNumber() 
{
    return _toWaferScribeNumber.getValue();
}
public CsParameter getToWaferScribeNumberCsElement() 
{
    return _toWaferScribeNumber;
}
public void setToWaferScribeNumber(String value) 
{
   _toWaferScribeNumber.setValue(value);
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


    
    
    
    

    
}

	
	   
private WafersDetailsSelection _wafersDetailsSelection = null;

public WafersDetailsSelection initWafersDetailsSelection() 
{
    if(_wafersDetailsSelection == null)
    {
        _wafersDetailsSelection = new WafersDetailsSelection(initChildNode("WafersDetailsSelection"));
    }
    return _wafersDetailsSelection;
}
public void setWafersDetailsSelection(WafersDetailsSelection value) 
{
   _wafersDetailsSelection=value;
}

	
	
public static class WafersDetailsSelection extends CsNode
{   
    public WafersDetailsSelection()
    {
        super("WafersDetailsSelection");
    }
    
    public WafersDetailsSelection(CsNode node)
    {
        super(node);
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


    
    
    
    

    
}

    

}  
    

    public LotBinsInProcessRequestDto() 
    {
        super("__service");
        setServiceType("LotBinsInProcess");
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
