::############################################################# 
::# Set product of used sub components pac-all
::############################################################# 
IF NOT EXIST "%CD%/generate.bat" (
	SET WORKING_DIR=%~dp0/..
	SET GEN_DIR=%~dp0
 ) ELSE (
	SET WORKING_DIR=%CD%/..
	SET GEN_DIR=%CD%
 )
 
set CP="%GEN_DIR%/codegeneration_1.0.0.jar"
set CP=%CP%;"%WORKING_DIR%/target/classes"
set CP=%CP%;"%WORKING_DIR%/target/lib/compile/*"

cd ..
java -cp %CP% org.eclipse.emf.mwe.core.WorkflowRunner de/znt/mdd/camstar/workflow/custom/workflow.mwe
cd %GEN_DIR%