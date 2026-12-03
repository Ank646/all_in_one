
package com.ti.tiemremoting;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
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
 *         &amp;lt;element name="strEGMapDrive" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strDestDrive" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strConnWEPC" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strConnTDS" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strAccBin1" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strAccBin2" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolSBL" type="{http://www.w3.org/2001/XMLSchema}boolean" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strRenameDierun" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolAugustech" type="{http://www.w3.org/2001/XMLSchema}boolean" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolNinja" type="{http://www.w3.org/2001/XMLSchema}boolean" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strAugustechMap" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strInspMapName" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strInspMapPath" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolOrej" type="{http://www.w3.org/2001/XMLSchema}boolean" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="strTesterID" type="{http://www.w3.org/2001/XMLSchema}string" minOccurs="0"/&amp;gt;
 *         &amp;lt;element name="boolSkipCM" type="{http://www.w3.org/2001/XMLSchema}boolean" minOccurs="0"/&amp;gt;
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
    "strEGMapDrive",
    "strDestDrive",
    "strConnWEPC",
    "strConnTDS",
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
    protected String strEGMapDrive;
    protected String strDestDrive;
    protected String strConnWEPC;
    protected String strConnTDS;
    @XmlElement(defaultValue = "1")
    protected String strAccBin1;
    protected String strAccBin2;
    @XmlElement(defaultValue = "true")
    protected Boolean boolSBL;
    protected String strRenameDierun;
    @XmlElement(defaultValue = "false")
    protected Boolean boolAugustech;
    @XmlElement(defaultValue = "false")
    protected Boolean boolNinja;
    protected String strAugustechMap;
    @XmlElement(defaultValue = "")
    protected String strInspMapName;
    @XmlElement(defaultValue = "")
    protected String strInspMapPath;
    @XmlElement(defaultValue = "true")
    protected Boolean boolOrej;
    protected String strTesterID;
    @XmlElement(defaultValue = "false")
    protected Boolean boolSkipCM;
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
     * Gets the value of the strEGMapDrive property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrEGMapDrive() {
        return strEGMapDrive;
    }

    /**
     * Sets the value of the strEGMapDrive property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrEGMapDrive(String value) {
        this.strEGMapDrive = value;
    }

    /**
     * Gets the value of the strDestDrive property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrDestDrive() {
        return strDestDrive;
    }

    /**
     * Sets the value of the strDestDrive property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrDestDrive(String value) {
        this.strDestDrive = value;
    }

    /**
     * Gets the value of the strConnWEPC property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrConnWEPC() {
        return strConnWEPC;
    }

    /**
     * Sets the value of the strConnWEPC property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrConnWEPC(String value) {
        this.strConnWEPC = value;
    }

    /**
     * Gets the value of the strConnTDS property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getStrConnTDS() {
        return strConnTDS;
    }

    /**
     * Sets the value of the strConnTDS property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setStrConnTDS(String value) {
        this.strConnTDS = value;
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
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isBoolSBL() {
        return boolSBL;
    }

    /**
     * Sets the value of the boolSBL property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     */
    public void setBoolSBL(Boolean value) {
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
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isBoolAugustech() {
        return boolAugustech;
    }

    /**
     * Sets the value of the boolAugustech property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     */
    public void setBoolAugustech(Boolean value) {
        this.boolAugustech = value;
    }

    /**
     * Gets the value of the boolNinja property.
     * 
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isBoolNinja() {
        return boolNinja;
    }

    /**
     * Sets the value of the boolNinja property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     */
    public void setBoolNinja(Boolean value) {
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
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isBoolOrej() {
        return boolOrej;
    }

    /**
     * Sets the value of the boolOrej property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     */
    public void setBoolOrej(Boolean value) {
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
     * @return
     *     possible object is
     *     {@link Boolean }
     *     
     */
    public Boolean isBoolSkipCM() {
        return boolSkipCM;
    }

    /**
     * Sets the value of the boolSkipCM property.
     * 
     * @param value
     *     allowed object is
     *     {@link Boolean }
     *     
     */
    public void setBoolSkipCM(Boolean value) {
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
