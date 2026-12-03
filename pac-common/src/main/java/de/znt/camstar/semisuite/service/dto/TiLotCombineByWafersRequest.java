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

package de.znt.camstar.semisuite.service.dto;

import de.znt.camstar.dto.base.CsNode;
import de.znt.camstar.dto.base.CsParameter;
import de.znt.camstar.dto.base.CsSerializeable;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TiLotCombineByWafersRequest
    extends LotCombineByWafersRequest
{
    /**
     * @param targetLot     Target Lot ID
     * @param fromContainer All containers that contain the target lot and the split lots. If <code>AutoSetNewContainerName</code> is true no split lot must be added
     */
    public TiLotCombineByWafersRequest(String targetLot, String... fromContainer)
    {
        super(targetLot, fromContainer);
    }

    private CsParameter carrier = getInputData().initNameChildParameter("Carrier", false);

    public String getCarrier()
    {
        return carrier.getValue();
    }

    public void setCarrier(String value)
    {
        carrier.setValue(value);
    }

    private CsParameter isHorizon = getInputData().initChildParameter("IsHorizon", false);

    public String isHorizon()
    {
        return isHorizon.getValue();
    }

    public void setIsHorizon(String value)
    {
        isHorizon.setValue(value);
    }

    private SlotMapDetails slotMapDetails = (SlotMapDetails) getInputData().addCsNodeList(new SlotMapDetails());

    public SlotMapDetails getSlotMapDetails()
    {
        return slotMapDetails;
    }

    public static class SlotMapDetails
        implements CsSerializeable
    {
        private List<SlotMapDetailsItem> slotMapDetailsItems = new ArrayList<SlotMapDetailsItem>();

        public Iterator<SlotMapDetailsItem> getSlotMapDetailsItems()
        {
            return slotMapDetailsItems.iterator();
        }

        public SlotMapDetailsItem addSlotMapDetailsItem()
        {
            SlotMapDetailsItem item = new SlotMapDetailsItem();
            slotMapDetailsItems.add(item);
            return item;
        }

        @Override
        public String getElementId()
        {
            return "SlotMapDetails";
        }

        @Override
        public Element buildDom(Document xmlDoc, Element parentNode)
        {
            Element thisNode = xmlDoc.createElement(getElementId());
            parentNode.appendChild(thisNode);

            Iterator<SlotMapDetailsItem> listIterator = getSlotMapDetailsItems();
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
                    addSlotMapDetailsItem().parseDom((Element) item);
                }
            }
        }

        public static class SlotMapDetailsItem
            extends CsNode
        {
            public SlotMapDetailsItem()
            {
                super("__listItem");
            }

            private CsParameter slotNumber = initChildParameter("SlotNumber", false);

            public String getSlotNumber()
            {
                return slotNumber.getValue();
            }

            public CsParameter getSlotNumberCsElement()
            {
                return slotNumber;
            }

            public void setSlotNumber(String value)
            {
                slotNumber.setValue(value);
            }

            private CsParameter waferNumber = initChildParameter("WaferNumber", false);

            public String getWaferNumber()
            {
                return waferNumber.getValue();
            }

            public CsParameter getWaferNumberCsElement()
            {
                return waferNumber;
            }

            public void setWaferNumber(String value)
            {
                waferNumber.setValue(value);
            }

            private CsParameter status = initChildParameter("Status", false);

            public String getStatus()
            {
                return status.getValue();
            }

            public void setStatus(String value)
            {
                status.setValue(value);
            }

            private CsParameter waferScribeNumber = initChildParameter("WaferScribeNumber", false);

            public String getWaferScribeNumber()
            {
                return waferScribeNumber.getValue();
            }

            public void setWaferScribeNumber(String value)
            {
                waferScribeNumber.setValue(value);
            }
        }
    }

    private Containers containers = (Containers) getInputData().addCsNodeList(new Containers());

    public Containers getContainers()
    {
        return containers;
    }

    public static class Containers
        implements CsSerializeable
    {
        private List<ContainersItem> containersItems = new ArrayList<ContainersItem>();

        public Iterator<ContainersItem> getContainersItems()
        {
            return containersItems.iterator();
        }

        public ContainersItem addContainersItem()
        {
            ContainersItem item = new ContainersItem();
            containersItems.add(item);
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
                    addContainersItem().parseDom((Element) item);
                }
            }
        }

        public static class ContainersItem
            extends CsNode
        {
            public ContainersItem()
            {
                super("__listItem");
            }

            private CsParameter container = initChildParameter("__name", false);

            public String getContainer()
            {
                return container.getValue();
            }

            public void setContainer(String value)
            {
                container.setValue(value);
            }
        }
    }
}
