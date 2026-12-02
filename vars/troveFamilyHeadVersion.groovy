/* Return the version number (the pinned patch, e.g. 8.4.13) of the live head of a
   datastore family (e.g. mysql 8.4), as registered in the given cloud.

   image-build-trove uses this so its throwaway test versions run the same DB
   container patch that users currently get, without hardcoding patch numbers that
   go stale every time a trove-datastore-version job ships a new one. */

def call(String cloudEnv, String datastore, String family) {
    def OSCredID
    def OSAuthURL
    def versionNumber
    script {
        switch(cloudEnv) {
          case "production":
            OSCredID = '6c8091b5-0e7d-4be5-8458-4e5a999acdd6'
            OSAuthURL = 'https://identity.rc.nectar.org.au/v3'
            break
          case "testing":
            OSCredID = 'cc826c4e-07fe-4a0c-b334-fb8100b23c7b'
            OSAuthURL = 'https://identity.rctest.nectar.org.au/v3'
            break
          case "development":
            OSCredID = 'bcb39a6c-5aca-4900-94aa-63fb4364d8c2'
            OSAuthURL = 'http://keystone.rcdev.nectar.org.au:5000/v3'
            break
        }
    }
    withCredentials([usernamePassword(credentialsId: OSCredID, usernameVariable: 'OS_USERNAME', passwordVariable: 'OS_PASSWORD')]) {
       versionNumber = sh(returnStdout: true, script: """#!/bin/bash -eu
       # `openstack datastore ...` needs python-troveclient, which only the
       # /opt/trove venv has (profile::core::trove_manage).
       . /opt/trove/bin/activate

       export OS_AUTH_URL=${OSAuthURL}
       export OS_PROJECT_DOMAIN_NAME=Default
       export OS_USER_DOMAIN_NAME=Default
       export OS_IDENTITY_API_VERSION=3
       export OS_PROJECT_NAME=trove

       openstack datastore version list ${datastore} -f value -c Name -c Version | awk -v f="${family}" '\$1 == f {print \$2}'
       """).trim()
    }
    if (!versionNumber) {
        error "No '${family}' version found for datastore ${datastore} in ${cloudEnv}"
    }
    echo "Live ${datastore} ${family} head in ${cloudEnv} is ${versionNumber}"
    return versionNumber
}
