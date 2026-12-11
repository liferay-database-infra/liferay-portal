/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.db.partition;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Mariano Álvaro Sáiz
 */
public class DBPartitionTest {

	@Test
	public void testSetCompanyIdWithSafeCloseable() {
		Assert.assertFalse(DBPartition.isIteratingPartitions());

		try (SafeCloseable safeCloseable1 =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(1);
			SafeCloseable safeCloseable2 =
				DBPartition.setCompanyIdWithSafeCloseable(1)) {

			_assertIteratingPartitions(1);

			try (SafeCloseable safeCloseable3 =
					DBPartition.setCompanyIdWithSafeCloseable(2)) {

				_assertIteratingPartitions(2);
			}

			_assertIteratingPartitions(1);
		}

		Assert.assertFalse(DBPartition.isIteratingPartitions());
		Assert.assertEquals(
			Long.valueOf(CompanyConstants.SYSTEM),
			CompanyThreadLocal.getCompanyId());
	}

	private void _assertIteratingPartitions(long companyId) {
		Assert.assertTrue(DBPartition.isIteratingPartitions());
		Assert.assertFalse(CompanyThreadLocal.isLocked());
		Assert.assertEquals(1, CTCollectionThreadLocal.getCTCollectionId());
		Assert.assertEquals(
			Long.valueOf(companyId), CompanyThreadLocal.getCompanyId());
	}

}