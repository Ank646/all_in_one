/*
 * Copyright (c) 2024, by znt Zentren fuer Neue Technologien GmbH.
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

package de.znt.camstar.semisuite.service.dto;

import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsSerializeable;
import de.znt.pac.TiConfig;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TiTrackInRequest
    extends TrackInRequest
{
    public TiTrackInRequest()
    {
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public TiTrackInRequest(String equipment, String processType, String container)
    {
        this(equipment, processType, new String[] {container});
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public TiTrackInRequest(String equipment, String processType, String[] containers)
    {
        super(equipment, processType, containers);
        if (TiConfig.getCrossShopFloor())
        {
            this.setServiceType("WIPMain");
        }
        else
        {
            this.setServiceType(TiConfig.getShopFloor() + "WIPMain");
        }
    }

    public void setNumberOfStrips(String numberOfStrips)
    {
        CsParameter numberOfStrips1 = getInputData().initChildParameter("NumberOfStrips");
        numberOfStrips1.setValue(numberOfStrips);
    }

    public void setValidateOnly(Boolean validateOnly)
    {
        CsParameter tiValidateOnly = getInputData().initChildParameter("TI_ValidateOnly");
        tiValidateOnly.setValue(validateOnly ? "true" : "false");
    }

    public void setSkipCarrierValidation(Boolean skipCarrierValidation)
    {
        CsParameter tiSkipCarrierValidation = getInputData().initChildParameter("TI_SkipCarrierValidation");
        tiSkipCarrierValidation.setValue(skipCarrierValidation ? "true" : "false");
    }

    private TIChildEqpValidationList _tIChildEqpValidationList = null;

    public TIChildEqpValidationList initTIChildEqpValidationList()
    {
        if(_tIChildEqpValidationList == null)
        {
            _tIChildEqpValidationList = (TIChildEqpValidationList) getInputData().addCsNodeList(new TIChildEqpValidationList());
        }
        return _tIChildEqpValidationList;
    }

    public TIChildEqpValidationList getTIChildEqpValidationList()
    {
        initTIChildEqpValidationList();
        return (TIChildEqpValidationList) getInputData().getChildNodeList("TI_ChildEqpValidationList");
    }

    public void setTIChildEqpValidationList(TIChildEqpValidationList value)
    {
        _tIChildEqpValidationList = value;
    }


    public static class TIChildEqpValidationList
            implements CsSerializeable
    {
        private List<TIChildEqpValidationListItem> _tIChildEqpValidationListItems = new ArrayList<TIChildEqpValidationListItem>();

        public Iterator<TIChildEqpValidationListItem> getTIChildEqpValidationListItems()
        {
            return _tIChildEqpValidationListItems.iterator();
        }

        public TIChildEqpValidationListItem addTIChildEqpValidationListItem()
        {
            TIChildEqpValidationListItem item = new TIChildEqpValidationListItem();
            _tIChildEqpValidationListItems.add(item);
            return item;
        }

        @Override
        public String getElementId()
        {
            return "TI_ChildEqpValidationList";
        }

        @Override
        public Element buildDom(Document xmlDoc, Element parentNode)
        {
            Element thisNode = xmlDoc.createElement(getElementId());
            parentNode.appendChild(thisNode);

            Iterator<TIChildEqpValidationListItem> listIterator = getTIChildEqpValidationListItems();
            while (listIterator.hasNext())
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
                    addTIChildEqpValidationListItem().parseDom((Element) item);
                }
            }
        }

        public static class TIChildEqpValidationListItem
                extends CsNode
        {

            private CsParameter _equipment = initNameChildParameter("Equipment", false);

            public TIChildEqpValidationListItem()
            {
                super("__listItem");
            }

            public String getEquipment()
            {
                return _equipment.getValue();
            }

            public void setEquipment(String value)
            {
                _equipment.setValue(value);
            }

            public CsParameter getEquipmentCsElement()
            {
                return _equipment;
            }
        }
    }
}
