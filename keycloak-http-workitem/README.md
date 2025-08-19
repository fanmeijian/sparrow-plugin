用于调用与keycloak链接的workitem
1.在deploy xml中，配置
new cn.sparrowmini.KecloakHttpWorkItemHandler(authUrl,reamName,clientId,credential)
2.记住在keycloak的client里必须启用service account功能。

ADDING THE WORK ITEM HANDLER TO BUSINESS CENTRAL AS A CUSTOM TASK
Open Business Central
Click the gear icon in the upper-right corner
Click "Custom Tasks Administration"
Click the "Add Custom Task" button
Upload the myconcatworkitem-1.0.0-SNAPSHOT.jar file. After the upload, the Custom Task should appear in the list of Custom Tasks in the same window as the "Add Custom Task" button
Locate the Custom Task (MyConcatDefinitions) in the list and activate it


INSTALLING THE CUSTOM TASK IN YOUR PROJECT
Open your project in Business Central and click "Settings"
Click "Custom Tasks" on the left corner
Click the "Install" button of the Custom Task (MyConcatDefinitions)
Click the "Save" button
On the left side of the screen, click "Dependencies"
Click "Add from Repository" and then search for the "myconcatworkitem" artifact and select it
Click the "Save" button and confirm the dialog
USING THE CUSTOM TASK
Create a new Business Process
Add three process variables to the process. In "Properties", expand "Process Data" and add the following String variables:
firstName
lastName
fullName
Add a new Start Event
Add a new End Event
Click "Custom Tasks" (gear button on the left side of the screen), select "MyConcatDefinitions" and add it to the process
Select the node you just added and in Properties, expand "Data Assignments" and click the edit button
Bind the process variables to the Custom Task parameters and click OK
Add a Script Task to the process
Select the node you just added and in Properties, expand "Implementation/Execution" and add the following script: