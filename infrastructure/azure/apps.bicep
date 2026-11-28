@minLength(3)
@maxLength(17)
param prefix string
param location string = resourceGroup().location
param foundation object
param images object
param revisionSuffix string
param frontendOrigin string = foundation.frontendUrl
var names = ['ms-account','ms-emergencies','ms-incidents','ms-communities','api-gateway','frontend']
var keys = ['account','emergencies','incidents','communities','gateway','frontend']
var ports = [8081,8083,8084,8086,8080,80]
var databaseNames = ['account','emergencies','incidents','communities']
var urls = {account:'http://${prefix}-ms-account',emergencies:'http://${prefix}-ms-emergencies',incidents:'http://${prefix}-ms-incidents',communities:'http://${prefix}-ms-communities',gateway:'http://${prefix}-api-gateway'}
var databaseEnvironment = [for name in databaseNames:[
 {name:'${toUpper(name)}_DB_URL',value:'jdbc:mysql://${foundation.mysqlHost}:3306/instalert_${name}?sslMode=VERIFY_IDENTITY&connectionTimeZone=UTC'}
 {name:'${toUpper(name)}_DB_USER',value:'${name}_app'}
 {name:'${toUpper(name)}_DB_PASSWORD',secretRef:'db-password'}
]]
var applicationEnvironment = [
 [{name:'ACCOUNT_JWT_SECRET',secretRef:'jwt-secret'},{name:'ACCOUNT_CORS_ORIGINS',value:frontendOrigin}]
 [{name:'COMMUNITIES_SERVICE_URL',value:urls.communities},{name:'NOTIFICATIONS_INTERNAL_KEY',secretRef:'notification-key'},{name:'NOTIFICATIONS_WORKER_ENABLED',value:'true'},{name:'EMERGENCIES_CORS_ORIGINS',value:frontendOrigin}]
 [{name:'INCIDENTS_EVIDENCE_PROVIDER',value:'azure'},{name:'AZURE_STORAGE_BLOB_ENDPOINT',value:foundation.blobEndpoint},{name:'AZURE_STORAGE_BLOB_CONTAINER',value:'incident-evidence'},{name:'NOTIFICATIONS_INTERNAL_KEY',secretRef:'notification-key'},{name:'INCIDENTS_CORS_ORIGINS',value:frontendOrigin}]
 [{name:'EMERGENCIES_SERVICE_URL',value:urls.emergencies},{name:'NOTIFICATIONS_INTERNAL_KEY',secretRef:'notification-key'},{name:'COMMUNITIES_CORS_ORIGINS',value:frontendOrigin}]
 [{name:'ACCOUNT_SERVICE_URL',value:urls.account},{name:'EMERGENCIES_SERVICE_URL',value:urls.emergencies},{name:'INCIDENTS_SERVICE_URL',value:urls.incidents},{name:'COMMUNITIES_SERVICE_URL',value:urls.communities},{name:'GATEWAY_CORS_ORIGINS',value:frontendOrigin}]
 [{name:'GATEWAY_UPSTREAM',value:urls.gateway},{name:'ACCOUNT_DOCS_UPSTREAM',value:urls.account},{name:'EMERGENCIES_DOCS_UPSTREAM',value:urls.emergencies},{name:'INCIDENTS_DOCS_UPSTREAM',value:urls.incidents},{name:'COMMUNITIES_DOCS_UPSTREAM',value:urls.communities}]
]
var secretReferences = [for (name,i) in databaseNames:concat([
 {name:'db-password',keyVaultUrl:'${foundation.vaultUri}secrets/${name}-db-password',identity:foundation.identities[i].id}
],i == 0 ? [{name:'jwt-secret',keyVaultUrl:'${foundation.vaultUri}secrets/account-jwt-secret',identity:foundation.identities[i].id}] : [{name:'notification-key',keyVaultUrl:'${foundation.vaultUri}secrets/notifications-internal-key',identity:foundation.identities[i].id}])]
module apps './container-app.bicep' = [for (name,i) in names:{
 name:'app-${keys[i]}'
 params:{name:'${prefix}-${name}',location:location,environmentId:foundation.environmentId,image:images[keys[i]],registryHost:foundation.registryHost,pullIdentityId:foundation.pullIdentityId,appIdentityId:foundation.identities[i].id,targetPort:ports[i],publicIngress:i == 5,revisionSuffix:revisionSuffix,cpu:i >= 4 ? '0.25' : '0.5',memory:i >= 4 ? '0.5Gi' : '1Gi'
 environment:concat(i < 4 ? databaseEnvironment[i] : [],i < 5 ? [{name:'SPRING_PROFILES_ACTIVE',value:'azure'},{name:'JAVA_TOOL_OPTIONS',value:'-XX:MaxRAMPercentage=65 -XX:+ExitOnOutOfMemoryError'},{name:'AZURE_CLIENT_ID',value:foundation.identities[i].clientId}] : [],i > 0 && i < 4 ? [{name:'ACCOUNT_SERVICE_URL',value:urls.account}] : [],applicationEnvironment[i])
 secretReferences:i < 4 ? secretReferences[i] : []}
}]
output frontendUrl string = 'https://${apps[5].outputs.fqdn}'
output appNames array = [for (name,i) in names:apps[i].outputs.appName]
