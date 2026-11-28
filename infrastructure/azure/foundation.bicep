targetScope = 'resourceGroup'
@minLength(3)
@maxLength(17)
param prefix string = 'instalertdemo'
param location string = resourceGroup().location
@secure()
param bootstrapSecrets object
@secure()
param mysqlAdministratorPassword string
param mysqlSku string = 'Standard_B1ms'
param mysqlTier string = 'Burstable'
param mysqlVersion string = '8.4'
param mysqlStorageGB int = 32
@minValue(7)
@maxValue(35)
param backupRetentionDays int = 7
var suffix = uniqueString(subscription().subscriptionId, resourceGroup().id)
var appNames = ['ms-account', 'ms-emergencies', 'ms-incidents', 'ms-communities', 'api-gateway', 'frontend', 'db-init']
var secretNames = ['mysql-admin-password', 'account-db-password', 'emergencies-db-password', 'incidents-db-password', 'communities-db-password', 'account-jwt-secret', 'notifications-internal-key']
resource registry 'Microsoft.ContainerRegistry/registries@2023-07-01' = {
 name: 'acr${suffix}'
 location: location
 sku: {name:'Basic'}
 properties: {adminUserEnabled:false}
}
resource pullIdentity 'Microsoft.ManagedIdentity/userAssignedIdentities@2023-01-31' = {name:'${prefix}-pull',location:location}
resource identities 'Microsoft.ManagedIdentity/userAssignedIdentities@2023-01-31' = [for name in appNames:{name:'${prefix}-${name}-id',location:location}]
resource pullRole 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
 name: guid(registry.id,pullIdentity.id,'AcrPull')
 scope: registry
 properties: {principalId:pullIdentity.properties.principalId,principalType:'ServicePrincipal',roleDefinitionId:subscriptionResourceId('Microsoft.Authorization/roleDefinitions','7f951dda-4ed3-4680-a7ca-43fe172d538d')}
}
resource logs 'Microsoft.OperationalInsights/workspaces@2023-09-01' = {
 name:'${prefix}-logs'
 location:location
 properties:{sku:{name:'PerGB2018'},retentionInDays:30,workspaceCapping:{dailyQuotaGb:1}}
}
resource network 'Microsoft.Network/virtualNetworks@2023-11-01' = {
 name:'${prefix}-vnet'
 location:location
 properties:{addressSpace:{addressPrefixes:['10.42.0.0/16']},subnets:[
  {name:'apps',properties:{addressPrefix:'10.42.0.0/23',delegations:[{name:'container-apps',properties:{serviceName:'Microsoft.App/environments'}}]}}
  {name:'mysql',properties:{addressPrefix:'10.42.2.0/24',delegations:[{name:'mysql',properties:{serviceName:'Microsoft.DBforMySQL/flexibleServers'}}]}}
  {name:'endpoints',properties:{addressPrefix:'10.42.3.0/24',privateEndpointNetworkPolicies:'Disabled'}}
 ]}
}
resource mysqlDns 'Microsoft.Network/privateDnsZones@2020-06-01' = {name:'${prefix}.mysql.database.azure.com',location:'global'}
resource mysqlLink 'Microsoft.Network/privateDnsZones/virtualNetworkLinks@2020-06-01' = {parent:mysqlDns,name:'mysql-vnet',location:'global',properties:{registrationEnabled:false,virtualNetwork:{id:network.id}}}
resource mysql 'Microsoft.DBforMySQL/flexibleServers@2024-12-30' = {
 name:'${prefix}-mysql-${suffix}'
 location:location
 sku:{name:mysqlSku,tier:mysqlTier}
 properties:{administratorLogin:'instalertadmin',administratorLoginPassword:mysqlAdministratorPassword,version:mysqlVersion
  network:{delegatedSubnetResourceId:'${network.id}/subnets/mysql',privateDnsZoneResourceId:mysqlDns.id,publicNetworkAccess:'Disabled'}
  storage:{storageSizeGB:mysqlStorageGB,autoGrow:'Enabled'},backup:{backupRetentionDays:backupRetentionDays,geoRedundantBackup:'Disabled'},highAvailability:{mode:'Disabled'}}
 dependsOn:[mysqlLink]
}
resource databases 'Microsoft.DBforMySQL/flexibleServers/databases@2024-12-30' = [for name in ['account','emergencies','incidents','communities']:{parent:mysql,name:'instalert_${name}',properties:{charset:'utf8mb4',collation:'utf8mb4_0900_ai_ci'}}]
resource secureTransport 'Microsoft.DBforMySQL/flexibleServers/configurations@2024-12-30' = {parent:mysql,name:'require_secure_transport',properties:{value:'ON',source:'user-override'}}
resource vault 'Microsoft.KeyVault/vaults@2023-07-01' = {
 name:take('${prefix}-kv-${suffix}',24)
 location:location
 properties:{tenantId:subscription().tenantId,sku:{family:'A',name:'standard'},enableRbacAuthorization:true,enableSoftDelete:true,softDeleteRetentionInDays:90,enablePurgeProtection:true,publicNetworkAccess:'Enabled',accessPolicies:[]}
}
resource secrets 'Microsoft.KeyVault/vaults/secrets@2023-07-01' = [for name in secretNames:{parent:vault,name:name,properties:{value:name == 'mysql-admin-password' ? mysqlAdministratorPassword : bootstrapSecrets[name]}}]
// Per-secret access: runtime identities do not receive all vault credentials.
var secretBindings = [
 {app:0,secret:1},{app:0,secret:5},{app:1,secret:2},{app:1,secret:6}
 {app:2,secret:3},{app:2,secret:6},{app:3,secret:4},{app:3,secret:6}
 {app:6,secret:0},{app:6,secret:1},{app:6,secret:2},{app:6,secret:3},{app:6,secret:4}
]
module secretAccess './secret-access.bicep' = [for (binding,i) in secretBindings:{name:'secret-access-${i}',params:{vaultName:vault.name,secretName:secretNames[binding.secret],identityPrincipalId:identities[binding.app].properties.principalId},dependsOn:[secrets]}]
resource storage 'Microsoft.Storage/storageAccounts@2023-05-01' = {
 name:'st${suffix}'
 location:location
 kind:'StorageV2'
 sku:{name:'Standard_LRS'}
 properties:{supportsHttpsTrafficOnly:true,minimumTlsVersion:'TLS1_2',allowBlobPublicAccess:false,allowSharedKeyAccess:false,publicNetworkAccess:'Disabled'}
}
resource blobService 'Microsoft.Storage/storageAccounts/blobServices@2023-05-01' = {parent:storage,name:'default',properties:{deleteRetentionPolicy:{enabled:true,days:14},containerDeleteRetentionPolicy:{enabled:true,days:14},isVersioningEnabled:true}}
resource container 'Microsoft.Storage/storageAccounts/blobServices/containers@2023-05-01' = {parent:blobService,name:'incident-evidence',properties:{publicAccess:'None'}}
resource blobRole 'Microsoft.Authorization/roleAssignments@2022-04-01' = {
 name:guid(container.id,identities[2].id,'blob-contributor')
 scope:container
 properties:{principalId:identities[2].properties.principalId,principalType:'ServicePrincipal',roleDefinitionId:subscriptionResourceId('Microsoft.Authorization/roleDefinitions','ba92f5b4-2d11-453d-a403-e96b0029c9fe')}
}
resource blobDns 'Microsoft.Network/privateDnsZones@2020-06-01' = {name:'privatelink.blob.${az.environment().suffixes.storage}',location:'global'}
resource blobLink 'Microsoft.Network/privateDnsZones/virtualNetworkLinks@2020-06-01' = {parent:blobDns,name:'blob-vnet',location:'global',properties:{registrationEnabled:false,virtualNetwork:{id:network.id}}}
resource blobEndpoint 'Microsoft.Network/privateEndpoints@2023-11-01' = {name:'${prefix}-blob-pe',location:location,properties:{subnet:{id:'${network.id}/subnets/endpoints'},privateLinkServiceConnections:[{name:'blob',properties:{privateLinkServiceId:storage.id,groupIds:['blob']}}]}}
resource blobZoneGroup 'Microsoft.Network/privateEndpoints/privateDnsZoneGroups@2023-11-01' = {parent:blobEndpoint,name:'default',properties:{privateDnsZoneConfigs:[{name:'blob',properties:{privateDnsZoneId:blobDns.id}}]}}
resource environment 'Microsoft.App/managedEnvironments@2025-01-01' = {
 name:'${prefix}-env'
 location:location
 properties:{vnetConfiguration:{infrastructureSubnetId:'${network.id}/subnets/apps',internal:false},workloadProfiles:[{name:'Consumption',workloadProfileType:'Consumption'}],appLogsConfiguration:{destination:'log-analytics',logAnalyticsConfiguration:{customerId:logs.properties.customerId,sharedKey:logs.listKeys().primarySharedKey}}}
}
output registryName string = registry.name
output registryHost string = registry.properties.loginServer
output environmentId string = environment.id
output environmentDomain string = environment.properties.defaultDomain
output vaultName string = vault.name
output vaultUri string = vault.properties.vaultUri
output mysqlHost string = mysql.properties.fullyQualifiedDomainName
output blobEndpoint string = storage.properties.primaryEndpoints.blob
output pullIdentityId string = pullIdentity.id
output identities array = [for (name,i) in appNames: {name:name,id:identities[i].id,clientId:identities[i].properties.clientId}]
output frontendUrl string = 'https://${prefix}-frontend.${environment.properties.defaultDomain}'
