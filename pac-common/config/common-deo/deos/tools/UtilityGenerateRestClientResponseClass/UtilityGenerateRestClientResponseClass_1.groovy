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

package tools.UtilityGenerateRestClientResponseClass

import de.znt.pac.deo.annotations.Deo
import de.znt.pac.deo.annotations.DeoExecute
import groovy.transform.CompileStatic

import java.util.regex.Pattern

@CompileStatic
@Deo(description = '''
This DEO generates Java classes from a list of schema definitions. The process involves extracting class names and fields from each schema, preparing the fields, and then generating Java classes with appropriate getter and setter methods.
''')
class UtilityGenerateRestClientResponseClass_1
{

    @DeoExecute
    public void execute()
    {
        List<String> schemaList = getAllSchemas()

        def schemas = schemaList.collect {schema ->
            def className = extractClassName(schema)
            def fields = extractFields(schema)

            return [className, fields]
        }.findAll {it -> it[0] != null}

        schemas.each {schema ->
            String className = schema.get(0)
            String fieldsString = schema.get(1)

            def fields = prepareFields(fieldsString)
            def classString = generateJavaClass(className, fields)
            println "Generated Java Class for $className:"
            println classString
        }
    }

    private List<String> getAllSchemas()
    {
        def schemaList = ['''Build:
          type: object
          properties:
            version:
              type: string
            timeStamp:
              type: string''',
                          '''VersionDetails:
          type: object
          properties:
            name:
              type: string
            groupId:
              type: string
            build:
              $ref: '#/components/schemas/Build\'''',
                          '''BinCodeInfo:
          type: object
          properties:
            stripId:
              type: string
            binCode:
              type: integer
              format: int32
            startBinCount:
              type: integer
              format: int32
            endBinCount:
              type: integer
              format: int32
            count:
              type: integer
              format: int32
            totalCount:
              type: integer
              format: int32
            binName:
              type: string
            binQuality:
              type: string
            mfgArea:
              type: string''',
                          '''StripInfo:
      type: object
      properties:
        stripId:
          type: string
        stripSeq:
          type: integer
          format: int64
        revision:
          type: integer
          format: int32
        createDttm:
          type: string
          format: date-time
        mfgArea:
          type: string
        substrateSide:
          type: string
        orientation:
          type: integer
          format: int32
        lotId:
          type: string
        reason:
          type: string
        scrap:
          type: boolean
        totalBinCodeCount:
          type: integer
          format: int32
        binCodeCount:
          type: integer
          format: int32
        binCodes:
          type: array
          items:
            $ref: '#/components/schemas/BinCodeInfo\'
        inBinCodeCount:
          type: integer
          format: int32
        outBinCodeCount:
          type: integer
          format: int32
        inBinCodes:
          uniqueItems: true
          type: array
          items:
            type: integer
            format: int32
        outBinCodes:
          uniqueItems: true
          type: array
          items:
            type: integer
            format: int32''',
                          '''BinCodes:
          type: object
          properties:
            totalCount:
              type: object
              additionalProperties:
                type: integer
                format: int32
            count:
              type: object
              additionalProperties:
                type: integer
                format: int32''',
                          '''LotStripInfo:
          type: object
          properties:
            lot:
              type: string
            mfgArea:
              type: string
            binCodeCount:
              type: integer
              format: int32
            totalBinCodeCount:
              type: integer
              format: int32
            inBinCodeCount:
              type: integer
              format: int32
            outBinCodeCount:
              type: integer
              format: int32
            inBinCodes:
              uniqueItems: true
              type: array
              items:
                type: integer
                format: int32
            outBinCodes:
              uniqueItems: true
              type: array
              items:
                type: integer
                format: int32
            binCodes:
              $ref: '#/components/schemas/BinCodes\'
            strips:
              type: array
              items:
                $ref: '#/components/schemas/StripInfo\'
            stripCount:
              type: integer
              format: int32''',
                          '''StripBinCodeInfo:
          type: object
          properties:
            stripId:
              type: string
            mfgArea:
              type: string
            totalBinCodeCount:
              type: integer
              format: int32
            binCodeCount:
              type: integer
              format: int32
            binCodes:
              type: array
              items:
                $ref: '#/components/schemas/BinCodeInfo\'
            inBinCodeCount:
              type: integer
              format: int32
            outBinCodeCount:
              type: integer
              format: int32
            inBinCodes:
              uniqueItems: true
              type: array
              items:
                type: integer
                format: int32
            outBinCodes:
              uniqueItems: true
              type: array
              items:
                type: integer
                format: int32''',
                          '''StripMapUploadResult:
          type: object
          properties:
            status:
              type: integer
              format: int32
            message:
              type: string
            stripId:
              type: string
            lotId:
              type: string
            mfgArea:
              type: string
            stripSeq:
              type: string''']
        schemaList
    }

    Map prepareFields(String fieldsString)
    {
        //        def fieldPatternInner = Pattern.compile("(\\w+):(\\s+(type:|\$ref:)\\s+\\w+)")
        def fieldPatternInner = Pattern.compile("(\\w+):\\s+(type: (\\w+)|\\\$ref:\\s+(.+))")
        def fieldMatcherInner = fieldPatternInner.matcher(fieldsString)
        def fields = [:]
        while (fieldMatcherInner.find())
        {
            def fieldName = fieldMatcherInner.group(1)
            def group = fieldMatcherInner.group(2)
            def fieldType = group.trim().substring(6)
            if (group.startsWith("\$ref"))
            {
                fieldType = "Map"
            }
            fields.put(fieldName, fieldType)
        }

        return fields
    }

    String extractFields(String schemaString)
    {
        def fieldPattern = Pattern.compile("(properties:)([\\s\\S]*)")
        def fieldMatcher = fieldPattern.matcher(schemaString)
        def fieldsString = ""
        if (fieldMatcher.find())
        {
            fieldsString = fieldMatcher.group(2).trim()
        }

        return fieldsString
    }

    String extractClassName(String schemaString)
    {
        def classNamePattern = Pattern.compile("(\\w+):")
        def classNameMatcher = classNamePattern.matcher(schemaString)
        def className = ""
        if (classNameMatcher.find())
        {
            className = classNameMatcher.group(1)
        }

        return className
    }

    // Generate the Java class
    def generateJavaClass(String className, Map schema)
    {
        def classString = "public class $className {\n\n"
        schema.each {entry ->
            String propName = entry.key
            def propValue = entry.value
            if (propValue.equals("Map"))
            {
                classString += "    private ${propName.capitalize()} ${propName};\n\n"
                classString += "    public ${propName.capitalize()} get${propName.capitalize()}() {\n"
                classString += "        return ${propName};\n"
                classString += "    }\n\n"
                classString += "    public void set${propName.capitalize()}(${propName.capitalize()} ${propName}) {\n"
                classString += "        this.${propName} = ${propName};\n"
                classString += "    }\n\n"
            }
            else
            {
                def propValueAsStr = propValue as String
                classString += "    private ${propValueAsStr.capitalize()} $propName;\n\n"
                classString += "    public ${propValueAsStr.capitalize()} get${propName.capitalize()}() {\n"
                classString += "        return $propName;\n"
                classString += "    }\n\n"
                classString += "    public void set${propName.capitalize()}(${propValueAsStr.capitalize()} $propName) {\n"
                classString += "        this.$propName = $propName;\n"
                classString += "    }\n\n"
            }
        }
        classString += "}"
        return classString
    }

}
