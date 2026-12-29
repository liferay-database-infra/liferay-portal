#!/bin/bash

#
# Upgrade a copy of a database with a released bundle, and tell if one module
# gets to the version that the bundle needs. PostgreSQL only.
#
# The source database and the source bundle do not change. The script makes a
# new database, <source database>-<name>, and a copy of the bundle in the work
# directory. It stops if one of them exists. It prints the commands that remove
# them, and it does not run them.
#
# Usage:
#   upgrade_check.sh <bundle>/liferay-dxp <source database> <module> <name> <work directory> [module jar]
#
# Example, a patch and then the next release:
#   upgrade_check.sh ~/bundles/2026.q3.0/liferay-dxp old-db com.liferay.segments.service patch /tmp/check segments.jar
#   upgrade_check.sh ~/bundles/2026.q4.2/liferay-dxp old-db-patch com.liferay.segments.service next /tmp/check
#
# The connection comes from PGHOST, PGPORT, PGUSER, and PGPASSWORD. CHECK_INDEX
# (0 to 99) moves the ports, so that two checks can run at the same time.
#
# Exit code: 0 PASS, 1 FAIL, 2 it could not run.
#

set -o nounset
set -o pipefail

function main {
	if [ ${#} -lt 5 ]
	then
		sed -n '3,/^$/s/^# \{0,1\}//p' "${0}" >&2

		exit 2
	fi

	local bundle="${1%/}"
	local source_database="${2}"
	local module="${3}"
	local name="${4}"
	local work_dir="${5%/}"
	local jar="${6:-}"

	export PGHOST="${PGHOST:-localhost}"
	export PGPORT="${PGPORT:-5432}"
	export PGUSER="${PGUSER:-postgres}"

	database="${source_database}-${name}"

	local copy="${work_dir}/${database}"
	local index="${CHECK_INDEX:-0}"
	local log="${work_dir}/${database}.log"

	[[ "${database}${module}" =~ ^[A-Za-z0-9._-]+$ ]] || _die "a name has a character that is not a letter, a number, a dot, a hyphen, or an underscore"
	[ ${#database} -le 63 ] || _die "the database name ${database} is longer than 63 characters"
	[[ -z ${jar} ]] || [[ -f ${jar} ]] || _die "there is no jar ${jar}"
	[[ -d ${bundle}/tools/portal-tools-db-upgrade-client ]] || _die "${bundle} has no upgrade client"
	[[ ! -e ${copy} ]] || _die "${copy} exists"

	local bundle_jar

	bundle_jar=$(cd "${bundle}" && find osgi -name "${module}.jar" | head -n 1)

	[[ -n ${bundle_jar} ]] || _die "the bundle has no ${module}.jar"

	local required

	required=$(unzip -p "${jar:-${bundle}/${bundle_jar}}" META-INF/MANIFEST.MF | tr -d '\r' | sed -n 's/^Liferay-Require-SchemaVersion: *//p')

	[[ -n ${required} ]] || _die "the jar has no Liferay-Require-SchemaVersion"

	echo "1/3 Copy the database and the bundle"

	createdb --template "${source_database}" "${database}" || _die "the copy of the database failed. Stop each program that uses ${source_database}."

	mkdir -p "${copy}/data" "${copy}/logs" "${copy}/work"

	rsync --archive --exclude=/data --exclude='/glowroot*' --exclude=/logs --exclude=/osgi/state --exclude='/portal-*.properties' --exclude=/work "${bundle}/" "${copy}/" || _die "the copy of the bundle failed"

	if [[ -n ${jar} ]]
	then
		cp "${jar}" "${copy}/${bundle_jar}" || _die "the copy of the jar failed"
	fi

	printf 'networkBindHost="127.0.0.1"\nnetworkPublishHost="127.0.0.1"\nsidecarHttpPort="AUTO"\ntransportTcpPort="%s"\n' "$((9340 + index))" > "${copy}/osgi/configs/com.liferay.portal.search.elasticsearch8.configuration.ElasticsearchConfiguration.config"

	local client="${copy}/tools/portal-tools-db-upgrade-client"

	printf 'dir=./tomcat\nextra.lib.dirs=bin\nglobal.lib.dir=lib\nportal.dir=webapps/ROOT\nserver.detector.server.id=tomcat\n' > "${client}/app-server.properties"

	(
		umask 077

		cat > "${client}/portal-upgrade-ext.properties" <<- EOF
		jdbc.default.driverClassName=org.postgresql.Driver
		jdbc.default.maximumPoolSize=15
		jdbc.default.minimumIdle=1
		jdbc.default.password=${PGPASSWORD:-}
		jdbc.default.url=jdbc:postgresql://${PGHOST}:${PGPORT}/${database}
		jdbc.default.username=${PGUSER}
		liferay.home=../../
		module.framework.properties.osgi.console=localhost:$((11500 + index))
		upgrade.database.dl.storage.check.disabled=true
		EOF
	)

	local version_sql="select schemaVersion || ' ' || state_ from Release_ where servletContextName = '${module}'"

	local before

	before=$(_query "${version_sql}") || _die "the version cannot be read"

	[[ -n ${before} ]] || _die "the database has no Release_ row for ${module}"

	echo "2/3 Run the upgrade client, log ${log}"

	(cd "${client}" && nice ./db_upgrade_client.sh -j "-Xmx3g" < /dev/null) > "${log}" 2>&1

	local exit_code="${?}"

	cat "${client}"/logs/upgrade.log >> "${log}" 2> /dev/null

	local after

	after=$(_query "${version_sql}")

	echo "3/3 Read the result"
	echo "steps of the module that ran:"

	command grep --only-matching --extended-regexp "Completed upgrade process ${module%.service}\.[A-Za-z0-9_.\$]+" "${log}" | awk '!seen[$0]++ {print "  " $4}'

	local problems

	problems=$(command grep --extended-regexp "Unable to upgrade ${module} |Could not resolve module: ${module}|possible end nodes|too many clients already" "${log}" | cut -c 1-240 | sort -u | head -n 5)

	[[ -z ${problems} ]] || echo "${problems}"

	local result=FAIL

	if [[ ${after} == "${required} 0" ]] && [[ -z ${problems} ]] && [[ ${exit_code} -eq 0 ]]
	then
		result=PASS
	fi

	echo "${result} ${module}: before ${before% *}, after ${after% *} (state ${after#* }), needs ${required}, client exit code ${exit_code}"
	echo "to remove: dropdb '${database}'; rm -fr '${copy}'"

	[[ ${result} == PASS ]]
}

function _die {
	echo "ERROR ${1}" >&2

	exit 2
}

function _query {
	psql --dbname "${database}" --no-align --set ON_ERROR_STOP=1 --tuples-only --command "${1}"
}

main "${@}"
