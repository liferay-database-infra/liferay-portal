/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.tools.db.migration.importer;

import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import com.mysql.cj.jdbc.JdbcStatement;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Types;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import javax.sql.DataSource;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Mariano Álvaro Sáiz
 */
public class DBCopyTablesProcessTest {

	@Test
	@TestInfo("LPD-110028")
	public void testCopyTable() throws Exception {
		DataSource dataSource = Mockito.mock(DataSource.class);

		Connection connection = Mockito.mock(Connection.class);

		PreparedStatement preparedStatement = Mockito.mock(
			PreparedStatement.class);

		Mockito.when(
			preparedStatement.isWrapperFor(JdbcStatement.class)
		).thenReturn(
			true
		);

		JdbcStatement jdbcStatement = Mockito.mock(JdbcStatement.class);

		Mockito.when(
			preparedStatement.unwrap(JdbcStatement.class)
		).thenReturn(
			jdbcStatement
		);

		Mockito.when(
			preparedStatement.executeQuery()
		).thenReturn(
			Mockito.mock(ResultSet.class)
		);

		Mockito.when(
			connection.prepareStatement(Mockito.anyString())
		).thenReturn(
			preparedStatement
		);

		Mockito.when(
			dataSource.getConnection()
		).thenReturn(
			connection
		);

		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			dataSource, Mockito.mock(DataSource.class));

		Map<String, List<String>> sourceColumnNamesMap =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_sourceColumnNamesMap");

		String columnName = RandomTestUtil.randomString();
		String tableName = RandomTestUtil.randomString();

		sourceColumnNamesMap.put(
			tableName, new ArrayList<>(Arrays.asList(columnName)));

		Map<String, List<String>> targetColumnNamesMap =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_targetColumnNamesMap");

		targetColumnNamesMap.put(
			tableName, new ArrayList<>(Arrays.asList(columnName)));

		ReflectionTestUtil.invoke(
			dbCopyTablesProcess, "_copyTable",
			new Class<?>[] {String.class, String.class}, tableName, tableName);

		Mockito.verify(
			jdbcStatement
		).enableStreamingResults();
	}

	@Test
	@TestInfo("LPD-110097")
	public void testGetAndSetColumnFailsWhenTargetColumnIsNotText() {
		try {
			ReflectionTestUtil.invoke(
				new DBCopyTablesProcess(null, null), "_getAndSetColumn",
				new Class<?>[] {
					String.class, int.class, PreparedStatement.class,
					ResultSet.class, int.class, int.class
				},
				RandomTestUtil.randomString(), RandomTestUtil.randomInt(), null,
				null, Types.OTHER, Types.INTEGER);

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof PortalException);
			Assert.assertEquals("Invalid type 1111", exception.getMessage());
		}
	}

	@Test
	@TestInfo({"LPD-110097", "LPD-110098", "LPD-110100", "LPD-124597"})
	public void testGetPostgreSQLColumnType() {
		_testGetPostgreSQLColumnType(
			0, Types.CHAR, RandomTestUtil.randomInt(), "text");
		_testGetPostgreSQLColumnType(0, Types.NUMERIC, 0, "numeric");
		_testGetPostgreSQLColumnType(1, Types.NUMERIC, 0, "numeric(1, 0)");
		_testGetPostgreSQLColumnType(
			10, Types.CHAR, RandomTestUtil.randomInt(), "varchar(10)");
		_testGetPostgreSQLColumnType(10, Types.DECIMAL, 0, "numeric(10, 0)");
		_testGetPostgreSQLColumnType(10, Types.DECIMAL, 2, "decimal(30, 16)");
		_testGetPostgreSQLColumnType(
			10, Types.NCHAR, RandomTestUtil.randomInt(), "varchar(10)");
		_testGetPostgreSQLColumnType(20, Types.DECIMAL, -2, "numeric");
		_testGetPostgreSQLColumnType(20, Types.DECIMAL, 18, "numeric(20, 18)");
		_testGetPostgreSQLColumnType(30, Types.NUMERIC, 0, "numeric(30, 0)");
		_testGetPostgreSQLColumnType(
			75, Types.NVARCHAR, RandomTestUtil.randomInt(), "varchar(75)");
		_testGetPostgreSQLColumnType(
			75, Types.VARCHAR, RandomTestUtil.randomInt(), "varchar(75)");
		_testGetPostgreSQLColumnType(
			DB.SQL_VARCHAR_MAX_SIZE_THRESHOLD, Types.VARCHAR,
			RandomTestUtil.randomInt(), "text");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), -101, RandomTestUtil.randomInt(),
			"timestamp with time zone");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), -102, RandomTestUtil.randomInt(),
			"timestamp with time zone");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), -155, RandomTestUtil.randomInt(),
			"timestamp with time zone");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), 100, RandomTestUtil.randomInt(),
			"double precision");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), 101, RandomTestUtil.randomInt(),
			"double precision");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.BIGINT,
			RandomTestUtil.randomInt(), "bigint");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.BINARY,
			RandomTestUtil.randomInt(), "bytea");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.BIT, RandomTestUtil.randomInt(),
			"bool");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.BLOB, RandomTestUtil.randomInt(),
			"oid");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.BOOLEAN,
			RandomTestUtil.randomInt(), "bool");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.CLOB, RandomTestUtil.randomInt(),
			"text");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.DATE, RandomTestUtil.randomInt(),
			"timestamp");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.DOUBLE,
			RandomTestUtil.randomInt(), "double precision");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.FLOAT, RandomTestUtil.randomInt(),
			"double precision");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.INTEGER,
			RandomTestUtil.randomInt(), "integer");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.LONGNVARCHAR,
			RandomTestUtil.randomInt(), "text");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.LONGVARBINARY,
			RandomTestUtil.randomInt(), "bytea");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.LONGVARCHAR,
			RandomTestUtil.randomInt(), "text");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.NCLOB, RandomTestUtil.randomInt(),
			"text");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.OTHER, RandomTestUtil.randomInt(),
			null);
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.REAL, RandomTestUtil.randomInt(),
			"double precision");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.SMALLINT,
			RandomTestUtil.randomInt(), "integer");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.TIME, RandomTestUtil.randomInt(),
			"time");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.TIMESTAMP,
			RandomTestUtil.randomInt(), "timestamp");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.TIMESTAMP_WITH_TIMEZONE,
			RandomTestUtil.randomInt(), "timestamp with time zone");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.TINYINT,
			RandomTestUtil.randomInt(), "integer");
		_testGetPostgreSQLColumnType(
			RandomTestUtil.randomInt(), Types.VARBINARY,
			RandomTestUtil.randomInt(), "bytea");

		_testGetPostgreSQLColumnTypeWithLiferayGeneratedTable();
		_testGetPostgreSQLColumnTypeWithQuartzTable();
		_testGetPostgreSQLColumnTypeWithTargetTable();
	}

	@Test
	public void testValidateTables() {
		_testValidateTables(
			Arrays.asList("userId"), Arrays.asList("userId", "screenName"));
	}

	@Test
	@TestInfo("LPD-110096")
	public void testValidateTablesFailsWhenColumnNamesDiffer() {
		try {
			_testValidateTables(
				Arrays.asList("emailAddress", "userId"),
				Arrays.asList("screenName", "userId"));

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof IllegalArgumentException);
			Assert.assertEquals(
				"Column emailAddress of source table User_ does not exist in " +
					"target table User_ in the default schema\n",
				exception.getMessage());
		}
	}

	@Test
	public void testValidateTablesFailsWhenMissingColumn() {
		try {
			_testValidateTables(
				Arrays.asList("userId", "screenName", "email"),
				Arrays.asList("userId", "screenName"));

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(exception instanceof IllegalArgumentException);
			Assert.assertEquals(
				"Column email of source table User_ does not exist in target " +
					"table User_ in the default schema\n",
				exception.getMessage());
		}
	}

	private void _testGetPostgreSQLColumnType(
		int columnSize, int dataType, DBCopyTablesProcess dbCopyTablesProcess,
		int decimalDigits, String expectedPostgreSQLColumnType,
		String tableName) {

		Assert.assertEquals(
			expectedPostgreSQLColumnType,
			ReflectionTestUtil.invoke(
				dbCopyTablesProcess, "_getPostgreSQLColumnType",
				new Class<?>[] {int.class, int.class, int.class, String.class},
				columnSize, dataType, decimalDigits, tableName));
	}

	private void _testGetPostgreSQLColumnType(
		int columnSize, int dataType, int decimalDigits,
		String expectedPostgreSQLColumnType) {

		_testGetPostgreSQLColumnType(
			columnSize, dataType, new DBCopyTablesProcess(null, null),
			decimalDigits, expectedPostgreSQLColumnType,
			RandomTestUtil.randomString());
	}

	private void _testGetPostgreSQLColumnTypeWithLiferayGeneratedTable() {
		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			null, null);

		Set<String> liferayGeneratedTableNames =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_liferayGeneratedTableNames");

		liferayGeneratedTableNames.add("LiferayTable");

		_testGetPostgreSQLColumnType(
			0, Types.BLOB, dbCopyTablesProcess, 0, "oid", "LiferayTable");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "bytea",
			"CustomTable");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "oid",
			"LiferayTable");
		_testGetPostgreSQLColumnType(
			1, Types.BIT, dbCopyTablesProcess, 0, "bool", "LiferayTable");
		_testGetPostgreSQLColumnType(
			1, Types.NUMERIC, dbCopyTablesProcess, 0, "bool", "LiferayTable");
		_testGetPostgreSQLColumnType(
			1, Types.NUMERIC, dbCopyTablesProcess, 0, "numeric(1, 0)",
			"CustomTable");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "bool", "LiferayTable");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "integer", "CustomTable");
		_testGetPostgreSQLColumnType(
			30, Types.NUMERIC, dbCopyTablesProcess, 0, "numeric(30, 0)",
			"LiferayTable");
		_testGetPostgreSQLColumnType(
			5, Types.SMALLINT, dbCopyTablesProcess, 0, "bool", "LiferayTable");
		_testGetPostgreSQLColumnType(
			75, Types.VARCHAR, dbCopyTablesProcess, 0, "varchar(75)",
			"LiferayTable");
	}

	private void _testGetPostgreSQLColumnTypeWithQuartzTable() {
		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			null, null);

		_testGetPostgreSQLColumnType(
			0, Types.BLOB, dbCopyTablesProcess, 0, "bytea", "QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "bytea",
			"QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			1, Types.NUMERIC, dbCopyTablesProcess, 0, "bool", "QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			13, Types.NUMERIC, dbCopyTablesProcess, 4, "decimal(30, 16)",
			"QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "bool", "QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			5, Types.SMALLINT, dbCopyTablesProcess, 0, "bool", "QUARTZ_TEST");
	}

	private void _testGetPostgreSQLColumnTypeWithTargetTable() {
		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			null, null);

		Set<String> liferayGeneratedTableNames =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_liferayGeneratedTableNames");

		liferayGeneratedTableNames.add("LiferayTable");

		Map<String, List<String>> targetColumnNamesMap =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_targetColumnNamesMap");

		targetColumnNamesMap.put("LiferayTable", new ArrayList<>());
		targetColumnNamesMap.put("QUARTZ_TEST", new ArrayList<>());
		targetColumnNamesMap.put("TargetTable", new ArrayList<>());

		_testGetPostgreSQLColumnType(
			0, Types.BLOB, dbCopyTablesProcess, 0, "bytea", "QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			0, Types.BLOB, dbCopyTablesProcess, 0, "oid", "TargetTable");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "bytea",
			"QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "oid",
			"LiferayTable");
		_testGetPostgreSQLColumnType(
			0, Types.LONGVARBINARY, dbCopyTablesProcess, 0, "oid",
			"TargetTable");
		_testGetPostgreSQLColumnType(
			1, Types.NUMERIC, dbCopyTablesProcess, 0, "bool", "TargetTable");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "bool", "LiferayTable");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "bool", "QUARTZ_TEST");
		_testGetPostgreSQLColumnType(
			3, Types.TINYINT, dbCopyTablesProcess, 0, "bool", "TargetTable");
	}

	private void _testValidateTables(
		List<String> sourceColumnNames, List<String> targetColumnNamess) {

		DBCopyTablesProcess dbCopyTablesProcess = new DBCopyTablesProcess(
			null, null);

		Map<String, List<String>> sourceColumnNamesMap =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_sourceColumnNamesMap");

		Map<String, List<String>> targetColumnNamesMap =
			ReflectionTestUtil.getFieldValue(
				dbCopyTablesProcess, "_targetColumnNamesMap");

		sourceColumnNamesMap.put("User_", sourceColumnNames);
		targetColumnNamesMap.put("User_", targetColumnNamess);

		Set<String> tableNames = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

		tableNames.add("User_");

		ReflectionTestUtil.invoke(
			dbCopyTablesProcess, "_validateTables",
			new Class<?>[] {Set.class, Set.class}, tableNames, tableNames);
	}

}