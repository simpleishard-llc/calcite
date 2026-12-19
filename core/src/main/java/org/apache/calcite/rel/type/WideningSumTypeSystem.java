/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to you under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.calcite.rel.type;

import org.apache.calcite.sql.type.SqlTypeName;

/**
 * Type system in which {@code SUM} of an integer narrower than {@code BIGINT}
 * returns {@code BIGINT}, as PostgreSQL does.
 *
 * <p>The default type system gives {@code SUM} the type of its argument, so a
 * total beyond the 32-bit range wraps without an error.
 *
 * <p>Select it with the connection property
 * {@code typeSystem=org.apache.calcite.rel.type.WideningSumTypeSystem#INSTANCE}.
 */
public class WideningSumTypeSystem extends RelDataTypeSystemImpl {
  public static final RelDataTypeSystem INSTANCE = new WideningSumTypeSystem();

  @Override public RelDataType deriveSumType(RelDataTypeFactory typeFactory,
      RelDataType argumentType) {
    final SqlTypeName typeName = argumentType.getSqlTypeName();
    switch (typeName) {
    case TINYINT:
    case SMALLINT:
    case INTEGER:
    case UTINYINT:
    case USMALLINT:
    case UINTEGER:
      return typeFactory.createTypeWithNullability(
          typeFactory.createSqlType(SqlTypeName.BIGINT),
          argumentType.isNullable());
    default:
      return super.deriveSumType(typeFactory, argumentType);
    }
  }
}
