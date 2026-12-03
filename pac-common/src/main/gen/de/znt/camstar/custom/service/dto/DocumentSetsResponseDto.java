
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

public abstract class DocumentSetsResponseDto
        extends CsResponse {


    private ResponseData _responseData = (ResponseData) addCsNode(new ResponseData());

    public ResponseData getResponseData() {
        return _responseData;
    }

    public void setResponseData(ResponseData value) {
        _responseData = value;
    }


    public static class ResponseData extends CsNode {
        public ResponseData() {
            super("__responseData");
        }

        public ResponseData(CsNode node) {
            super(node);
        }


        private CsParameter _completionMsg = initChildParameter("CompletionMsg", false);

        public String getCompletionMsg() {
            return _completionMsg.getValue();
        }

        public CsParameter getCompletionMsgCsElement() {
            return _completionMsg;
        }

        public void setCompletionMsg(String value) {
            _completionMsg.setValue(value);
        }


        private DocumentSets _documentSets = (DocumentSets) addCsNodeList(new DocumentSets());

        public DocumentSets getDocumentSets() {
            return _documentSets;
        }


        public static class DocumentSets implements CsSerializeable {
            private List<DocumentSetsItem> _documentSetsItems = new ArrayList<DocumentSetsItem>();

            public Iterator<DocumentSetsItem> getDocumentSetsItems() {
                return _documentSetsItems.iterator();
            }

            public DocumentSetsItem addDocumentSetsItem() {
                DocumentSetsItem item = new DocumentSetsItem();
                _documentSetsItems.add(item);
                return item;
            }

            @Override
            public String getElementId() {
                return "DocumentSets";
            }

            @Override
            public Element buildDom(Document xmlDoc, Element parentNode) {
                Element thisNode = xmlDoc.createElement(getElementId());
                parentNode.appendChild(thisNode);

                Iterator<DocumentSetsItem> listIterator = getDocumentSetsItems();
                while (listIterator.hasNext()) {
                    listIterator.next().buildDom(xmlDoc, thisNode);
                }
                return thisNode;
            }

            @Override
            public void parseDom(Element parentNode) {
                NodeList childNodes = parentNode.getChildNodes();
                int length = childNodes.getLength();
                for (int index = 0; index < length; index++) {
                    Node item = childNodes.item(index);
                    if (item instanceof Element) {
                        addDocumentSetsItem().parseDom((Element) item);
                    }
                }
            }


            public static class DocumentSetsItem extends CsNode {

                public DocumentSetsItem() {

                    super("DocumentSetDetails");


                }


                private CsParameter _id = initChildParameter("__Id", false);

                public String getId() {
                    return _id.getValue();
                }

                public CsParameter getIdCsElement() {
                    return _id;
                }

                public void setId(String value) {
                    _id.setValue(value);
                }


                private CsParameter _documentBrowseMode = initChildParameter("DocumentBrowseMode", false);

                public String getDocumentBrowseMode() {
                    return _documentBrowseMode.getValue();
                }

                public CsParameter getDocumentBrowseModeCsElement() {
                    return _documentBrowseMode;
                }

                public void setDocumentBrowseMode(String value) {
                    _documentBrowseMode.setValue(value);
                }


                private CsParameter _identifier = initChildParameter("Identifier", false);

                public String getIdentifier() {
                    return _identifier.getValue();
                }

                public CsParameter getIdentifierCsElement() {
                    return _identifier;
                }

                public void setIdentifier(String value) {
                    _identifier.setValue(value);
                }


                private CsParameter _sourceObjectName = initChildParameter("SourceObjectName", false);

                public String getSourceObjectName() {
                    return _sourceObjectName.getValue();
                }

                public CsParameter getSourceObjectNameCsElement() {
                    return _sourceObjectName;
                }

                public void setSourceObjectName(String value) {
                    _sourceObjectName.setValue(value);
                }


                private CsParameter _sourceObjectRevision = initChildParameter("SourceObjectRevision", false);

                public String getSourceObjectRevision() {
                    return _sourceObjectRevision.getValue();
                }

                public CsParameter getSourceObjectRevisionCsElement() {
                    return _sourceObjectRevision;
                }

                public void setSourceObjectRevision(String value) {
                    _sourceObjectRevision.setValue(value);
                }


                private CsParameter _sourceObjectType = initChildParameter("SourceObjectType", false);

                public String getSourceObjectType() {
                    return _sourceObjectType.getValue();
                }

                public CsParameter getSourceObjectTypeCsElement() {
                    return _sourceObjectType;
                }

                public void setSourceObjectType(String value) {
                    _sourceObjectType.setValue(value);
                }


                private Parent _parent = (Parent) addCsNode(new Parent());

                public Parent getParent() {
                    return _parent;
                }

                public void setParent(Parent value) {
                    _parent = value;
                }


                public static class Parent extends CsNode {
                    public Parent() {
                        super("__parent");
                    }

                    public Parent(CsNode node) {
                        super(node);
                    }


                    private CsParameter _id = initChildParameter("__Id", false);

                    public String getId() {
                        return _id.getValue();
                    }

                    public CsParameter getIdCsElement() {
                        return _id;
                    }

                    public void setId(String value) {
                        _id.setValue(value);
                    }


                }


                private Document _document = (Document) addCsNode(new Document());

                public Document getDocument() {
                    return _document;
                }

                public void setDocument(Document value) {
                    _document = value;
                }


                public static class Document extends CsNode {
                    public Document() {
                        super("Document");
                    }

                    public Document(CsNode node) {
                        super(node);
                    }


                    private CsParameter _name = initChildParameter("__name", false);

                    public String getName() {
                        return _name.getValue();
                    }

                    public CsParameter getNameCsElement() {
                        return _name;
                    }

                    public void setName(String value) {
                        _name.setValue(value);
                    }


                    private CsParameter _rev = initChildParameter("__rev", false);

                    public String getRev() {
                        return _rev.getValue();
                    }

                    public CsParameter getRevCsElement() {
                        return _rev;
                    }

                    public void setRev(String value) {
                        _rev.setValue(value);
                    }


                    private CsParameter _useROR = initChildParameter("__useROR", false);

                    public String getUseROR() {
                        return _useROR.getValue();
                    }

                    public CsParameter getUseRORCsElement() {
                        return _useROR;
                    }

                    public void setUseROR(String value) {
                        _useROR.setValue(value);
                    }


                    private CsParameter _id = initChildParameter("__Id", false);

                    public String getId() {
                        return _id.getValue();
                    }

                    public CsParameter getIdCsElement() {
                        return _id;
                    }

                    public void setId(String value) {
                        _id.setValue(value);
                    }


                }


                private DocumentSet _documentSet = (DocumentSet) addCsNode(new DocumentSet());

                public DocumentSet getDocumentSet() {
                    return _documentSet;
                }

                public void setDocumentSet(DocumentSet value) {
                    _documentSet = value;
                }


                public static class DocumentSet extends CsNode {
                    public DocumentSet() {
                        super("DocumentSet");
                    }

                    public DocumentSet(CsNode node) {
                        super(node);
                    }


                    private CsParameter _name = initChildParameter("__name", false);

                    public String getName() {
                        return _name.getValue();
                    }

                    public CsParameter getNameCsElement() {
                        return _name;
                    }

                    public void setName(String value) {
                        _name.setValue(value);
                    }


                    private CsParameter _id = initChildParameter("__Id", false);

                    public String getId() {
                        return _id.getValue();
                    }

                    public CsParameter getIdCsElement() {
                        return _id;
                    }

                    public void setId(String value) {
                        _id.setValue(value);
                    }


                }


            }

        }


    }

    /**
     * Sets the exception data
     *
     * @param errorCode   to set
     * @param description to set
     * @return CsExceptionData
     */
    public final CsExceptionData setExceptionData(String errorCode, String description) {
        CsExceptionData origExceptionData = getExceptionData();
        CsExceptionData exceptionData = setException(errorCode, description);
        if (origExceptionData == null) {
            getResponseData().addCsNode(exceptionData);
        }
        return exceptionData;
    }


    public DocumentSetsResponseDto() {
        super("__service");
        setServiceType("GUIUtility");
    }


    protected void buildDom(Document xmlDoc) {
        Element xmlRoot = xmlDoc.getDocumentElement();
        buildDom(xmlDoc, xmlRoot);
    }

    protected void parseDom(Document xmlDoc) {
        Element xmlRoot = xmlDoc.getDocumentElement();
        parseDom(xmlRoot);
    }


}
