/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.auth;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.db.partition.DBPartition;
import com.liferay.portal.kernel.instance.PortalInstancePool;
import com.liferay.portal.kernel.model.CompanyConstants;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author István András Dézsi
 * @author Alberto Chaparro
 */
public class CompanyInheritableThreadLocalCallableTest {

	@Before
	public void setUp() {
		_portalInstancePoolMockedStatic = Mockito.mockStatic(
			PortalInstancePool.class);

		_portalInstancePoolMockedStatic.when(
			PortalInstancePool::getDefaultCompanyId
		).thenReturn(
			1L
		);
	}

	@After
	public void tearDown() {
		_portalInstancePoolMockedStatic.close();
	}

	@Test
	public void test() throws Exception {
		_test(1L, false);
		_test(2L, true);
		_test(CompanyConstants.SYSTEM, false);
	}

	@Test
	public void testCallWhenIteratingPartitions() throws Exception {
		_testCallWhenIteratingPartitions(1L);
		_testCallWhenIteratingPartitions(2L);
	}

	private void _test(Long companyId, boolean locked) throws Exception {
		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(companyId)) {

			Assert.assertEquals(
				companyId,
				new CompanyInheritableThreadLocalCallable<Long>(
					CompanyThreadLocal::getCompanyId
				).call());

			Assert.assertEquals(
				locked,
				new CompanyInheritableThreadLocalCallable<>(
					CompanyThreadLocal::isLocked
				).call());
		}
	}

	private void _testCallWhenIteratingPartitions(Long companyId)
		throws Exception {

		CompanyInheritableThreadLocalCallable<Long>
			companyInheritableThreadLocalCallable = null;

		try (SafeCloseable safeCloseable =
				DBPartition.setCompanyIdWithSafeCloseable(companyId)) {

			companyInheritableThreadLocalCallable =
				new CompanyInheritableThreadLocalCallable<>(
					() -> {
						Assert.assertTrue(DBPartition.isIteratingPartitions());
						Assert.assertFalse(CompanyThreadLocal.isLocked());

						return CompanyThreadLocal.getCompanyId();
					});
		}

		Assert.assertEquals(
			companyId, companyInheritableThreadLocalCallable.call());

		Assert.assertFalse(DBPartition.isIteratingPartitions());
	}

	private MockedStatic<PortalInstancePool> _portalInstancePoolMockedStatic;

}