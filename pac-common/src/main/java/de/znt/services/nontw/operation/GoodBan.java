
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

package de.znt.services.nontw.operation;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;


/**
 * &lt;p&gt;Java class for anonymous complex type.
 * 
 * &lt;p&gt;The following schema fragment specifies the expected content contained within this class.
 * 
 * &lt;pre&gt;
 * &amp;lt;complexType&amp;gt;
 *   &amp;lt;complexContent&amp;gt;
 *     &amp;lt;restriction base="{http://www.w3.org/2001/XMLSchema}anyType"&amp;gt;
 *       &amp;lt;sequence&amp;gt;
 *         &amp;lt;element name="strDierun" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strWaferNo" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="intType" type="{http://www.w3.org/2001/XMLSchema}int"/&amp;gt;
 *       &amp;lt;/sequence&amp;gt;
 *     &amp;lt;/restriction&amp;gt;
 *   &amp;lt;/complexContent&amp;gt;
 * &amp;lt;/complexType&amp;gt;
 * &lt;/pre&gt;
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
    "strDierun",
    "strWaferNo",
    "intType"
})
@XmlRootElement(name = "GoodBan")
public class GoodBan {

    protected String strDierun;
    protected String strWaferNo;
    protected int intType;

    /**
     * Gets the value of the strDierun property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrDierun() {
        return strDierun;
    }

    /**
     * Sets the value of the strDierun property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrDierun(String value) {
        this.strDierun = value;
    }

    /**
     * Gets the value of the strWaferNo property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrWaferNo() {
        return strWaferNo;
    }

    /**
     * Sets the value of the strWaferNo property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrWaferNo(String value) {
        this.strWaferNo = value;
    }

    /**
     * Gets the value of the intType property.
     * 
     */
    public int getIntType() {
        return intType;
    }

    /**
     * Sets the value of the intType property.
     * 
     */
    public void setIntType(int value) {
        this.intType = value;
    }

}
