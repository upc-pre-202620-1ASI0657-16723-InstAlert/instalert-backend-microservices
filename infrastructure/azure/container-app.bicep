param name string
param location string
param environmentId string
param image string
param registryHost string
param pullIdentityId string
param appIdentityId string
param environment array
param secretReferences array = []
param targetPort int
param publicIngress bool = false
param revisionSuffix string
param cpu string = '0.5'
param memory string = '1Gi'
param minReplicas int = 1
param maxReplicas int = 1
var healthPath = targetPort == 80 ? '/healthz' : '/actuator/health'
resource app 'Microsoft.App/containerApps@2025-01-01' = {
 name:name
 location:location
 identity:{type:'UserAssigned',userAssignedIdentities:{'${pullIdentityId}':{},'${appIdentityId}':{}}}
 properties:{managedEnvironmentId:environmentId,workloadProfileName:'Consumption',configuration:{activeRevisionsMode:'Single',secrets:secretReferences,registries:[{server:registryHost,identity:pullIdentityId}],ingress:{external:publicIngress,targetPort:targetPort,transport:'http',allowInsecure:!publicIngress}}
 template:{revisionSuffix:revisionSuffix,containers:[{name:'app',image:image,env:environment,resources:{cpu:json(cpu),memory:memory},probes:[
  {type:'Startup',httpGet:{path:targetPort == 80 ? healthPath : '${healthPath}/liveness',port:targetPort},initialDelaySeconds:5,periodSeconds:10,timeoutSeconds:10,failureThreshold:40}
  {type:'Readiness',httpGet:{path:targetPort == 80 ? healthPath : '${healthPath}/readiness',port:targetPort},periodSeconds:15,timeoutSeconds:10,failureThreshold:3}
  {type:'Liveness',httpGet:{path:targetPort == 80 ? healthPath : '${healthPath}/liveness',port:targetPort},periodSeconds:20,timeoutSeconds:5,failureThreshold:3}
 ]}],scale:{minReplicas:minReplicas,maxReplicas:maxReplicas}}}
}
output fqdn string = app.properties.configuration.ingress.fqdn
output appName string = app.name
