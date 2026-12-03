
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
 *         &amp;lt;element name="strProber" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strAccBin1" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strAccBin2" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolSBL" type="{http://www.w3.org/2001/XMLSchema}boolean"/&amp;gt;
 *         &amp;lt;element name="strRenameDierun" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolAugustech" type="{http://www.w3.org/2001/XMLSchema}boolean"/&amp;gt;
 *         &amp;lt;element name="boolNinja" type="{http://www.w3.org/2001/XMLSchema}boolean"/&amp;gt;
 *         &amp;lt;element name="strAugustechMap" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strInspMapName" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strInspMapPath" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolOrej" type="{http://www.w3.org/2001/XMLSchema}boolean"/&amp;gt;
 *         &amp;lt;element name="strTesterID" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolSkipCM" type="{http://www.w3.org/2001/XMLSchema}boolean"/&amp;gt;
 *         &amp;lt;element name="strScribe" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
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
    "strProber",
    "strAccBin1",
    "strAccBin2",
    "boolSBL",
    "strRenameDierun",
    "boolAugustech",
    "boolNinja",
    "strAugustechMap",
    "strInspMapName",
    "strInspMapPath",
    "boolOrej",
    "strTesterID",
    "boolSkipCM",
    "strScribe"
})
@XmlRootElement(name = "ConvertProberMapToNamMap")
public class ConvertProberMapToNamMap {

    protected String strDierun;
    protected String strWaferNo;
    protected String strProber;
    protected String strAccBin1;
    protected String strAccBin2;
    protected boolean boolSBL;
    protected String strRenameDierun;
    protected boolean boolAugustech;
    protected boolean boolNinja;
    protected String strAugustechMap;
    protected String strInspMapName;
    protected String strInspMapPath;
    protected boolean boolOrej;
    protected String strTesterID;
    protected boolean boolSkipCM;
    protected String strScribe;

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
     * Gets the value of the strProber property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrProber() {
        return strProber;
    }

    /**
     * Sets the value of the strProber property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrProber(String value) {
        this.strProber = value;
    }

    /**
     * Gets the value of the strAccBin1 property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrAccBin1() {
        return strAccBin1;
    }

    /**
     * Sets the value of the strAccBin1 property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrAccBin1(String value) {
        this.strAccBin1 = value;
    }

    /**
     * Gets the value of the strAccBin2 property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrAccBin2() {
        return strAccBin2;
    }

    /**
     * Sets the value of the strAccBin2 property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrAccBin2(String value) {
        this.strAccBin2 = value;
    }

    /**
     * Gets the value of the boolSBL property.
     * 
     */
    public boolean isBoolSBL() {
        return boolSBL;
    }

    /**
     * Sets the value of the boolSBL property.
     * 
     */
    public void setBoolSBL(boolean value) {
        this.boolSBL = value;
    }

    /**
     * Gets the value of the strRenameDierun property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrRenameDierun() {
        return strRenameDierun;
    }

    /**
     * Sets the value of the strRenameDierun property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrRenameDierun(String value) {
        this.strRenameDierun = value;
    }

    /**
     * Gets the value of the boolAugustech property.
     * 
     */
    public boolean isBoolAugustech() {
        return boolAugustech;
    }

    /**
     * Sets the value of the boolAugustech property.
     * 
     */
    public void setBoolAugustech(boolean value) {
        this.boolAugustech = value;
    }

    /**
     * Gets the value of the boolNinja property.
     * 
     */
    public boolean isBoolNinja() {
        return boolNinja;
    }

    /**
     * Sets the value of the boolNinja property.
     * 
     */
    public void setBoolNinja(boolean value) {
        this.boolNinja = value;
    }

    /**
     * Gets the value of the strAugustechMap property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrAugustechMap() {
        return strAugustechMap;
    }

    /**
     * Sets the value of the strAugustechMap property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrAugustechMap(String value) {
        this.strAugustechMap = value;
    }

    /**
     * Gets the value of the strInspMapName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrInspMapName() {
        return strInspMapName;
    }

    /**
     * Sets the value of the strInspMapName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrInspMapName(String value) {
        this.strInspMapName = value;
    }

    /**
     * Gets the value of the strInspMapPath property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrInspMapPath() {
        return strInspMapPath;
    }

    /**
     * Sets the value of the strInspMapPath property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrInspMapPath(String value) {
        this.strInspMapPath = value;
    }

    /**
     * Gets the value of the boolOrej property.
     * 
     */
    public boolean isBoolOrej() {
        return boolOrej;
    }

    /**
     * Sets the value of the boolOrej property.
     * 
     */
    public void setBoolOrej(boolean value) {
        this.boolOrej = value;
    }

    /**
     * Gets the value of the strTesterID property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrTesterID() {
        return strTesterID;
    }

    /**
     * Sets the value of the strTesterID property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrTesterID(String value) {
        this.strTesterID = value;
    }

    /**
     * Gets the value of the boolSkipCM property.
     * 
     */
    public boolean isBoolSkipCM() {
        return boolSkipCM;
    }

    /**
     * Sets the value of the boolSkipCM property.
     * 
     */
    public void setBoolSkipCM(boolean value) {
        this.boolSkipCM = value;
    }

    /**
     * Gets the value of the strScribe property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrScribe() {
        return strScribe;
    }

    /**
     * Sets the value of the strScribe property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrScribe(String value) {
        this.strScribe = value;
    }

}
