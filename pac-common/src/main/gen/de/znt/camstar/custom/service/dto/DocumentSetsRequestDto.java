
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
import org.w3c.dom.Document;
import org.w3c.dom.Element;


public abstract class DocumentSetsRequestDto<T extends DocumentSetsResponseDto>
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


    
    
    
	
	   
private DocumentSets _documentSets = null;

public DocumentSets initDocumentSets() 
{
    if(_documentSets == null)
    {
        _documentSets = new DocumentSets(initChildNode("DocumentSets"));
    }
    return _documentSets;
}
public void setDocumentSets(DocumentSets value) 
{
   _documentSets=value;
}

	
	
public static class DocumentSets extends CsNode
{   
    public DocumentSets()
    {
        super("DocumentSets");
    }
    
    public DocumentSets(CsNode node)
    {
        super(node);
    }
    
    
	    
    
    
    

	private CsParameter _document = initChildParameter("Document", false);
	
public String getDocument() 
{
    return _document.getValue();
}
public CsParameter getDocumentCsElement() 
{
    return _document;
}
public void setDocument(String value) 
{
   _document.setValue(value);
}



	private CsParameter _documentBrowseMode = initChildParameter("DocumentBrowseMode", false);
	
public String getDocumentBrowseMode() 
{
    return _documentBrowseMode.getValue();
}
public CsParameter getDocumentBrowseModeCsElement() 
{
    return _documentBrowseMode;
}
public void setDocumentBrowseMode(String value) 
{
   _documentBrowseMode.setValue(value);
}



	private CsParameter _documentSet = initChildParameter("DocumentSet", false);
	
public String getDocumentSet() 
{
    return _documentSet.getValue();
}
public CsParameter getDocumentSetCsElement() 
{
    return _documentSet;
}
public void setDocumentSet(String value) 
{
   _documentSet.setValue(value);
}



	private CsParameter _identifier = initChildParameter("Identifier", false);
	
public String getIdentifier() 
{
    return _identifier.getValue();
}
public CsParameter getIdentifierCsElement() 
{
    return _identifier;
}
public void setIdentifier(String value) 
{
   _identifier.setValue(value);
}



	private CsParameter _sourceObjectName = initChildParameter("SourceObjectName", false);
	
public String getSourceObjectName() 
{
    return _sourceObjectName.getValue();
}
public CsParameter getSourceObjectNameCsElement() 
{
    return _sourceObjectName;
}
public void setSourceObjectName(String value) 
{
   _sourceObjectName.setValue(value);
}



	private CsParameter _sourceObjectRevision = initChildParameter("SourceObjectRevision", false);
	
public String getSourceObjectRevision() 
{
    return _sourceObjectRevision.getValue();
}
public CsParameter getSourceObjectRevisionCsElement() 
{
    return _sourceObjectRevision;
}
public void setSourceObjectRevision(String value) 
{
   _sourceObjectRevision.setValue(value);
}



	private CsParameter _sourceObjectType = initChildParameter("SourceObjectType", false);
	
public String getSourceObjectType() 
{
    return _sourceObjectType.getValue();
}
public CsParameter getSourceObjectTypeCsElement() 
{
    return _sourceObjectType;
}
public void setSourceObjectType(String value) 
{
   _sourceObjectType.setValue(value);
}


    
    
    
    

    
}

    

}  
    

    public DocumentSetsRequestDto() 
    {
        super("__service");
        setServiceType("GUIUtility");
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
