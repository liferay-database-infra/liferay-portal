/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.release;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.dao.db.DBManagerImpl;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.DBType;
import com.liferay.portal.kernel.db.DBResourceUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeProcess;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.upgrade.internal.executor.UpgradeExecutor;
import com.liferay.portal.upgrade.internal.registry.UpgradeStepRegistry;
import com.liferay.portal.util.FileImpl;

import java.io.ByteArrayInputStream;
import java.io.File;

import java.net.URL;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;

/**
 * @author Luis Ortiz
 */
public class UpgradeDescriberTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		DBManagerUtil.setDBManager(new DBManagerImpl());

		FileUtil fileUtil = new FileUtil();

		fileUtil.setFile(new FileImpl());

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@After
	public void tearDown() {
		DBManagerUtil.setDBManager(null);
	}

	@Test
	public void testDescribeWithIndexesSQLAndTablesSQL() throws Exception {
		JSONObject moduleJSONObject = _getModuleJSONObject(
			StringBundler.concat(
				"create unique index IX_1 on TestTable (column1);\n",
				"create index IX_2 on TestTable ",
				"(column2[$COLUMN_LENGTH:75$]);\n\n",
				"create index IX_3 on TestTableRel (testTableId);\n"),
			StringBundler.concat(
				"create table TestTable (\n",
				"\ttestTableId LONG not null primary key,\n",
				"\tcolumn1 LONG,\n\tcolumn2 VARCHAR(75) null\n);\n\n",
				"create table TestTableRel (\n",
				"\tctCollectionId LONG default 0 not null,\n",
				"\ttestTableId LONG not null,\n",
				"\tprimary key (testTableId, ctCollectionId)\n);"));

		JSONObject schemaJSONObject = moduleJSONObject.getJSONObject("schema");

		Assert.assertEquals(
			JSONUtil.putAll(
				"create unique index IX_1 on TestTable (column1);",
				"create index IX_2 on TestTable (column2[$COLUMN_LENGTH:75$]);",
				"create index IX_3 on TestTableRel (testTableId);"
			).toString(),
			String.valueOf(schemaJSONObject.getJSONArray("indexes")));

		JSONObject tablesJSONObject = schemaJSONObject.getJSONObject("tables");

		Assert.assertEquals(
			"create table TestTable (testTableId LONG not null primary key, " +
				"column1 LONG, column2 VARCHAR(75) null);",
			tablesJSONObject.getString("TestTable"));
		Assert.assertEquals(
			StringBundler.concat(
				"create table TestTableRel (ctCollectionId LONG default 0 not ",
				"null, testTableId LONG not null, primary key (testTableId, ",
				"ctCollectionId));"),
			tablesJSONObject.getString("TestTableRel"));
		Assert.assertEquals(
			tablesJSONObject.toString(), 2, tablesJSONObject.length());
	}

	@Test
	public void testDescribeWithPortalIndexesSQLAndPortalTablesSQL()
		throws Exception {

		String indexesSQL = FileUtil.read(
			new File("../../../../sql/indexes.sql"));
		String tablesSQL = FileUtil.read(
			new File("../../../../sql/portal-tables.sql"));

		UpgradeDescriber upgradeDescriber = new UpgradeDescriber();

		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_jsonFactory", new JSONFactoryImpl());

		JSONObject schemaJSONObject = ReflectionTestUtil.invoke(
			upgradeDescriber, "_getSchemaJSONValue",
			new Class<?>[] {String.class, String.class}, indexesSQL, tablesSQL);

		JSONArray indexesJSONArray = schemaJSONObject.getJSONArray("indexes");

		Assert.assertEquals(
			indexesJSONArray.toString(),
			StringUtil.count(indexesSQL, "create "), indexesJSONArray.length());

		JSONObject tablesJSONObject = schemaJSONObject.getJSONObject("tables");

		Assert.assertEquals(
			DBResourceUtil.parseCreateTableSQL(tablesSQL),
			new TreeSet<>(tablesJSONObject.keySet()));
	}

	@Test
	public void testDescribeWithTypes() throws Exception {
		UpgradeDescriber upgradeDescriber = new UpgradeDescriber();

		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_jsonFactory", new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_upgradeExecutor",
			Mockito.mock(UpgradeExecutor.class));

		JSONObject jsonObject = upgradeDescriber.describe(
			Collections.emptySet(), true);

		JSONObject typesJSONObject = jsonObject.getJSONObject("types");

		Assert.assertEquals(
			new TreeSet<>(
				Arrays.asList(
					"BIGDECIMAL", "BLOB", "BOOLEAN", "DATE", "DOUBLE",
					"INTEGER", "LONG", "SBLOB", "STRING", "TEXT", "VARCHAR")),
			new TreeSet<>(typesJSONObject.keySet()));

		Set<DBType> dbTypes = DBManagerUtil.getDBTypes();

		for (String key : typesJSONObject.keySet()) {
			JSONObject typeJSONObject = typesJSONObject.getJSONObject(key);

			Assert.assertEquals(
				typeJSONObject.toString(), dbTypes.size(),
				typeJSONObject.length());
		}

		for (DBType dbType : dbTypes) {
			DB db = DBManagerUtil.getDB(dbType, null);

			Map<String, String> sqlTypeNames = db.getSQLTypeNames();

			for (Map.Entry<String, String> entry : sqlTypeNames.entrySet()) {
				JSONObject typeJSONObject = typesJSONObject.getJSONObject(
					entry.getKey());

				Assert.assertEquals(
					entry.getValue(),
					typeJSONObject.getString(dbType.getName()));
			}
		}
	}

	@Test
	public void testDescribeWithoutIndexesSQL() throws Exception {
		JSONObject moduleJSONObject = _getModuleJSONObject(
			null, "create table TestTable (testTableId LONG not null);");

		JSONObject schemaJSONObject = moduleJSONObject.getJSONObject("schema");

		JSONArray indexesJSONArray = schemaJSONObject.getJSONArray("indexes");

		Assert.assertEquals(
			indexesJSONArray.toString(), 0, indexesJSONArray.length());
	}

	@Test
	public void testDescribeWithoutTablesSQL() throws Exception {
		JSONObject moduleJSONObject = _getModuleJSONObject(
			RandomTestUtil.randomString(), null);

		Assert.assertTrue(moduleJSONObject.isNull("schema"));
	}

	@Test
	public void testGetOperationsJSONArray() {
		_assertOperationsJSONArray(
			"customChange",
			new DummyUpgradeProcess() {
			});
		_assertOperationsJSONArray(
			"customChange",
			new DummyUpgradeStep() {
			});
		_assertOperationsJSONArray("noop", new DummyUpgradeProcess());
		_assertOperationsJSONArray("noop", new DummyUpgradeStep());
	}

	private void _assertOperationsJSONArray(
		String expectedType, UpgradeStep upgradeStep) {

		JSONArray operationsJSONArray = ReflectionTestUtil.invoke(
			new UpgradeDescriber(), "_getOperationsJSONArray",
			new Class<?>[] {UpgradeStep.class}, upgradeStep);

		Assert.assertEquals(
			JSONUtil.putAll(
				JSONUtil.put("type", expectedType)
			).toString(),
			operationsJSONArray.toString());
	}

	private JSONObject _getModuleJSONObject(String indexesSQL, String tablesSQL)
		throws Exception {

		BundleContext bundleContext = Mockito.mock(BundleContext.class);
		Bundle bundle = Mockito.mock(Bundle.class);
		UpgradeExecutor upgradeExecutor = Mockito.mock(UpgradeExecutor.class);

		URL indexesURL = _getURL(indexesSQL);

		Mockito.when(
			bundle.getResource("/META-INF/sql/indexes.sql")
		).thenReturn(
			indexesURL
		);

		URL tablesURL = _getURL(tablesSQL);

		Mockito.when(
			bundle.getResource("/META-INF/sql/tables.sql")
		).thenReturn(
			tablesURL
		);

		String bundleSymbolicName = RandomTestUtil.randomString();

		Mockito.when(
			bundle.getSymbolicName()
		).thenReturn(
			bundleSymbolicName
		);

		Mockito.when(
			bundleContext.getBundles()
		).thenReturn(
			new Bundle[] {bundle}
		);

		Mockito.when(
			upgradeExecutor.getBundleSymbolicNames()
		).thenReturn(
			Collections.singleton(bundleSymbolicName)
		);

		Mockito.when(
			upgradeExecutor.getUpgradeStepRegistry(bundleSymbolicName)
		).thenReturn(
			Mockito.mock(UpgradeStepRegistry.class)
		);

		UpgradeDescriber upgradeDescriber = new UpgradeDescriber();

		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_bundleContext", bundleContext);
		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_jsonFactory", new JSONFactoryImpl());
		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_upgradeExecutor", upgradeExecutor);

		JSONObject jsonObject = upgradeDescriber.describe(
			Collections.emptySet(), true);

		JSONArray modulesJSONArray = jsonObject.getJSONArray("modules");

		Assert.assertEquals(
			modulesJSONArray.toString(), 1, modulesJSONArray.length());

		return modulesJSONArray.getJSONObject(0);
	}

	private URL _getURL(String sql) throws Exception {
		if (sql == null) {
			return null;
		}

		URL url = Mockito.mock(URL.class);

		Mockito.when(
			url.openStream()
		).thenReturn(
			new ByteArrayInputStream(sql.getBytes())
		);

		return url;
	}

}