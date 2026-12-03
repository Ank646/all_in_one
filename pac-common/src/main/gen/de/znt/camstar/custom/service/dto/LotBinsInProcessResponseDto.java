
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


import de.znt.camstar.dto.base.*;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public abstract class LotBinsInProcessResponseDto 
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



	private CsParameter _tIUnitLossQty = initChildParameter("TI_UnitLossQty", false);
	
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



	private CsParameter _tIUnprocessedQty = initChildParameter("TI_UnprocessedQty", false);
	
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

    
	
	    
private BinsSelection _binsSelection = (BinsSelection)addCsNodeList(new BinsSelection());
public BinsSelection getBinsSelection() 
{
    return _binsSelection;
}

	
	
public static class BinsSelection implements CsSerializeable
{
      private List<BinsSelectionItem> _binsSelectionItems = new ArrayList<BinsSelectionItem>();
    
      public Iterator<BinsSelectionItem> getBinsSelectionItems()
      {
          return _binsSelectionItems.iterator();
      }
        
      public BinsSelectionItem addBinsSelectionItem()
      {
         BinsSelectionItem item = new BinsSelectionItem();
         _binsSelectionItems.add(item);
         return item;
      }
      
    @Override
    public String getElementId()
    {
        return "BinsSelection";
    }
    
    @Override
    public Element buildDom(Document xmlDoc, Element parentNode)
    {
        Element thisNode = xmlDoc.createElement(getElementId());
        parentNode.appendChild(thisNode);
        
        Iterator<BinsSelectionItem> listIterator = getBinsSelectionItems();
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
                addBinsSelectionItem().parseDom((Element)item);
            }
        }
    }
    
        
        
public static class BinsSelectionItem extends CsNode
{   

    public BinsSelectionItem()
    {
        
            super("__listItem");
        
        
        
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


    
    
    
	
	   
private BinProduct _binProduct = (BinProduct)addCsNode(new BinProduct());

public BinProduct getBinProduct() 
{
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

	
	   
private TIRejectType _tIRejectType = (TIRejectType)addCsNode(new TIRejectType());

public TIRejectType getTIRejectType() 
{
    return _tIRejectType;
}
public void setTIRejectType(TIRejectType value) 
{
   _tIRejectType=value;
}

	
	
public static class TIRejectType extends CsNode
{   
    public TIRejectType()
    {
        super("TI_RejectType");
    }
    
    public TIRejectType(CsNode node)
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
    

    public LotBinsInProcessResponseDto() 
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
