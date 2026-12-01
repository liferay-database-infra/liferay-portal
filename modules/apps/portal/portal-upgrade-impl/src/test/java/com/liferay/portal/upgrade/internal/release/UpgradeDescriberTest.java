/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.upgrade.internal.release;

import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.DummyUpgradeProcess;
import com.liferay.portal.kernel.upgrade.DummyUpgradeStep;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.upgrade.internal.executor.UpgradeExecutor;
import com.liferay.portal.upgrade.internal.registry.UpgradeStepRegistry;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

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
		_bundleSymbolicName = RandomTestUtil.randomString();

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			UpgradeStepRegistrator.class,
			upgradeStepRegistry -> {
			},
			null);

		_upgradeStepRegistry = new UpgradeStepRegistry(
			bundleContext, true, _serviceRegistration.getReference());
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testDescribeWithCustomUpgradeSteps() {
		_upgradeStepRegistry.register(
			"0.0.0", "1.0.0",
			() -> {
			},
			new TestUpgradeProcess(),
			UpgradeProcessFactory.runSQL(RandomTestUtil.randomString()));

		_assertOperations(
			_getEdgeStepsJSONArray(0), "customChange", "customChange",
			"customChange");
	}

	@Test
	public void testDescribeWithDummyUpgradeSteps() {
		_upgradeStepRegistry.register(
			"0.0.0", "1.0.0", new DummyUpgradeProcess(),
			new DummyUpgradeStep());

		_assertOperations(_getEdgeStepsJSONArray(0), "noop", "noop");
	}

	@Test
	public void testDescribeWithInitialization() {
		_upgradeStepRegistry.registerInitialization();

		_upgradeStepRegistry.register(
			"1.0.0", "1.0.1",
			() -> {
			});

		_assertOperations(_getEdgeStepsJSONArray(0), "noop");
		_assertOperations(_getEdgeStepsJSONArray(1), "customChange");
	}

	@Test
	public void testDescribeWithPreAndPostUpgradeSteps() {
		_upgradeStepRegistry.register(
			"0.0.0", "1.0.0",
			new TestUpgradeProcess(
				new UpgradeStep[] {
					() -> {
					}
				},
				new UpgradeStep[] {new DummyUpgradeStep()}));

		_assertOperations(
			_getEdgeStepsJSONArray(0), "noop", "customChange", "customChange");
	}

	@Test
	public void testDescribeWithReleaseCreationUpgradeSteps() {
		_upgradeStepRegistry.registerReleaseCreationUpgradeSteps(
			new DummyUpgradeStep(),
			() -> {
			});

		_upgradeStepRegistry.register("0.0.1", "1.0.0", new DummyUpgradeStep());

		JSONObject moduleJSONObject = _getModuleJSONObject();

		_assertOperations(
			moduleJSONObject.getJSONArray("releaseCreationSteps"), "noop",
			"customChange");
	}

	@Test
	public void testDescribeWithSubclassesOfDummyUpgradeSteps() {
		_upgradeStepRegistry.register(
			"0.0.0", "1.0.0",
			new DummyUpgradeProcess() {
			},
			new DummyUpgradeStep() {
			},
			new TestDummyUpgradeProcess(), new TestDummyUpgradeStep());

		_assertOperations(
			_getEdgeStepsJSONArray(0), "customChange", "customChange",
			"customChange", "customChange");
	}

	private void _assertOperations(
		JSONArray stepsJSONArray, String... expectedOps) {

		List<String> ops = new ArrayList<>();

		for (int i = 0; i < stepsJSONArray.length(); i++) {
			JSONObject stepJSONObject = stepsJSONArray.getJSONObject(i);

			JSONArray operationsJSONArray = stepJSONObject.getJSONArray(
				"operations");

			JSONObject operationJSONObject = operationsJSONArray.getJSONObject(
				0);

			ops.add(operationJSONObject.getString("op"));

			Assert.assertEquals(
				operationJSONObject.toString(), 1,
				operationJSONObject.length());

			Assert.assertEquals(
				operationsJSONArray.toString(), 1,
				operationsJSONArray.length());
		}

		Assert.assertEquals(Arrays.asList(expectedOps), ops);
	}

	private JSONArray _getEdgeStepsJSONArray(int index) {
		JSONObject moduleJSONObject = _getModuleJSONObject();

		JSONArray edgesJSONArray = moduleJSONObject.getJSONArray("edges");

		JSONObject edgeJSONObject = edgesJSONArray.getJSONObject(index);

		return edgeJSONObject.getJSONArray("steps");
	}

	private JSONObject _getModuleJSONObject() {
		UpgradeExecutor upgradeExecutor = Mockito.mock(UpgradeExecutor.class);

		Mockito.when(
			upgradeExecutor.getBundleSymbolicNames()
		).thenReturn(
			Collections.singleton(_bundleSymbolicName)
		);

		Mockito.when(
			upgradeExecutor.getUpgradeInfos(_bundleSymbolicName)
		).thenReturn(
			_upgradeStepRegistry.getUpgradeInfos()
		);

		Mockito.when(
			upgradeExecutor.getUpgradeStepRegistry(_bundleSymbolicName)
		).thenReturn(
			_upgradeStepRegistry
		);

		UpgradeDescriber upgradeDescriber = new UpgradeDescriber();

		ReflectionTestUtil.setFieldValue(
			upgradeDescriber, "_upgradeExecutor", upgradeExecutor);

		JSONObject jsonObject = upgradeDescriber.describe(
			Collections.emptySet(), true);

		JSONArray modulesJSONArray = jsonObject.getJSONArray("modules");

		Assert.assertEquals(
			modulesJSONArray.toString(), 1, modulesJSONArray.length());

		return modulesJSONArray.getJSONObject(0);
	}

	private String _bundleSymbolicName;
	private ServiceRegistration<UpgradeStepRegistrator> _serviceRegistration;
	private UpgradeStepRegistry _upgradeStepRegistry;

	private static class TestDummyUpgradeProcess extends DummyUpgradeProcess {
	}

	private static class TestDummyUpgradeStep extends DummyUpgradeStep {
	}

	private static class TestUpgradeProcess extends UpgradeProcess {

		public TestUpgradeProcess() {
			this(new UpgradeStep[0], new UpgradeStep[0]);
		}

		public TestUpgradeProcess(
			UpgradeStep[] postUpgradeSteps, UpgradeStep[] preUpgradeSteps) {

			_postUpgradeSteps = postUpgradeSteps;
			_preUpgradeSteps = preUpgradeSteps;
		}

		@Override
		protected void doUpgrade() {
		}

		@Override
		protected UpgradeStep[] getPostUpgradeSteps() {
			return _postUpgradeSteps;
		}

		@Override
		protected UpgradeStep[] getPreUpgradeSteps() {
			return _preUpgradeSteps;
		}

		private final UpgradeStep[] _postUpgradeSteps;
		private final UpgradeStep[] _preUpgradeSteps;

	}

}