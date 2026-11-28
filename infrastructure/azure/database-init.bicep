param prefix string
param location string = resourceGroup().location
param foundation object
param image string
var secretNames=['mysql-admin-password','account-db-password','emergencies-db-password','incidents-db-password','communities-db-password']
var envNames=['MYSQL_ADMIN_PASSWORD','ACCOUNT_DB_PASSWORD','EMERGENCIES_DB_PASSWORD','INCIDENTS_DB_PASSWORD','COMMUNITIES_DB_PASSWORD']
var databaseSecretsEnvironment = [for (name,i) in secretNames:{name:envNames[i],secretRef:name}]
resource job 'Microsoft.App/jobs@2025-01-01' = {
 name:'${prefix}-db-init'
 location:location
 identity:{type:'UserAssigned',userAssignedIdentities:{'${foundation.pullIdentityId}':{},'${foundation.identities[6].id}':{}}}
 properties:{environmentId:foundation.environmentId,workloadProfileName:'Consumption',configuration:{triggerType:'Manual',replicaTimeout:300,replicaRetryLimit:1,manualTriggerConfig:{replicaCompletionCount:1,parallelism:1},registries:[{server:foundation.registryHost,identity:foundation.pullIdentityId}],secrets:[for name in secretNames:{name:name,keyVaultUrl:'${foundation.vaultUri}secrets/${name}',identity:foundation.identities[6].id}]},template:{containers:[{name:'initialize',image:image,resources:{cpu:json('0.25'),memory:'0.5Gi'},env:concat([{name:'MYSQL_HOST',value:foundation.mysqlHost},{name:'MYSQL_ADMIN_USER',value:'instalertadmin'},{name:'MYSQL_VERIFY_TLS',value:'true'}],databaseSecretsEnvironment)}]}}
}
output jobName string = job.name
