package org.cytoscape.network.merge.internal.util;

/*
 * #%L
 * Cytoscape Merge Impl (network-merge-impl)
 * $Id:$
 * $HeadURL:$
 * %%
 * Copyright (C) 2006 - 2013 The Cytoscape Consortium
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as 
 * published by the Free Software Foundation, either version 2.1 of the 
 * License, or (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 * 
 * You should have received a copy of the GNU General Lesser Public 
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */

import org.cytoscape.model.CyColumn;
import org.cytoscape.model.CyRow;
import org.cytoscape.model.CyTable;
import org.cytoscape.model.CyIdentifiable;
import org.cytoscape.model.CyNetwork;
import org.cytoscape.model.subnetwork.CyRootNetwork;
import org.cytoscape.network.merge.internal.conflict.AttributeConflictCollector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 *
 * 
 */
public class DefaultAttributeMerger implements AttributeMerger {

	protected final AttributeConflictCollector conflictCollector;
	protected final boolean uniqueListItems;

	public DefaultAttributeMerger(final AttributeConflictCollector conflictCollector) {
		this(conflictCollector, true);
	}

	/**
	 * @param uniqueListItems if true, duplicate values are removed when merging list columns;
	 *                        if false, list values are simply concatenated (CYTOSCAPE-13140)
	 */
	public DefaultAttributeMerger(final AttributeConflictCollector conflictCollector, final boolean uniqueListItems) {
		this.conflictCollector = conflictCollector;
		this.uniqueListItems = uniqueListItems;
	}

	@Override
	public <T extends CyIdentifiable> void mergeAttribute(final Map<T, CyColumn> mapGOAttr, final T graphObject, final CyColumn column,
			final CyNetwork network) {
		if ((mapGOAttr == null) || (graphObject == null) || (column == null))
			throw new java.lang.IllegalArgumentException("Required parameters cannot be null.");

    // System.out.println("network = "+network);
    // System.out.println("graphObj = "+graphObject);
		final CyRow cyRow = network.getRow(graphObject);
		final ColumnType colType = ColumnType.getType(column);

		for (Map.Entry<T, CyColumn> entryGOAttr : mapGOAttr.entrySet()) {
			final T from = entryGOAttr.getKey();
			final CyColumn fromColumn = entryGOAttr.getValue();
			final CyTable fromTable = fromColumn.getTable();
      // System.out.println("from = "+from);
      // System.out.println("fromTable = "+fromTable);
			final CyRow fromCyRow = fromTable.getRow(from.getSUID());
			final ColumnType fromColType = ColumnType.getType(fromColumn);

			if (colType == ColumnType.STRING) {
				Object fromValue = fromCyRow.get(fromColumn.getName(), fromColType.getType());
				if (fromValue != null && fromColType != colType) {
					fromValue = colType.castService(fromValue);
				}
				final String o2 = cyRow.get(column.getName(), String.class);

				if (o2 == null || o2.length() == 0) { // null or empty attribute
					cyRow.set(column.getName(), fromValue);
				} else if (fromValue != null && fromValue.equals(o2)) { // TODO: necessary?
					// the same, do nothing
				} else { // attribute conflict
					// add to conflict collector
					if (graphObject instanceof CyNetwork) {
						if (column.getName().equals(CyNetwork.NAME) || column.getName().equals(CyRootNetwork.SHARED_NAME)) {
							// We don't want to mess with the network name
							continue;
						}
					}
					conflictCollector.addConflict(from, fromColumn, graphObject, column);
				}
			} else if (!colType.isList()) { // simple type (Integer, Long, Double, Boolean)
				Object o1 = fromCyRow.get(fromColumn.getName(), fromColType.getType());
				Object o2 = cyRow.get(column.getName(), colType.getType());
				if (o1 != null && fromColType != colType) {
					o1 = colType.castService(o1);
				}

				// Object o2 = cyRow.get(column.getName(), colType.getType());
				if (o2 == null) {
					cyRow.set(column.getName(), o1);
          // System.out.println("Setting "+column.getName()+" to "+o1);
					// continue;
				} else if (o1 == null) {
					cyRow.set(column.getName(), o2);
          // System.out.println("Setting "+column.getName()+" to "+o2);
				} else if (o1.equals(o2)) {
					// continue; // the same, do nothing
				} else { // attribute conflict

          // System.out.println(column.getName()+" has a conflict");
					// add to conflict collector
					conflictCollector.addConflict(from, fromColumn, graphObject, column);
					// continue;
				}
			} else { // toattr is list type
				// TODO: use a conflict handler to handle this part?
				ColumnType plainType = colType.toPlain();

				final List<?> current = cyRow.getList(column.getName(), plainType.getType());
				// LinkedHashSet keeps the original order and makes the duplicate check O(1)
				final Collection<Object> l2 = uniqueListItems ? new LinkedHashSet<>() : new ArrayList<>();
				if (current != null) {
					l2.addAll(current);
				}

				if (!fromColType.isList()) {
					// Simple data type
					Object o1 = fromCyRow.get(fromColumn.getName(), fromColType.getType());
					if (o1 != null) {
						if (plainType != fromColType) {
							o1 = plainType.castService(o1);
						}
						l2.add(o1);
					}
				} else { // from list
					final ColumnType fromPlain = fromColType.toPlain();
					final List<?> list = fromCyRow.getList(fromColumn.getName(), fromPlain.getType());
					if(list == null)
						continue;

					for (final Object listValue:list) {
						if(listValue == null)
							continue;

						l2.add(plainType != fromPlain ? plainType.castService(listValue) : listValue);
					}
				}

				if(!l2.isEmpty()) {
					cyRow.set(column.getName(), new ArrayList<>(l2));
				}
			}
		}
	}
}
