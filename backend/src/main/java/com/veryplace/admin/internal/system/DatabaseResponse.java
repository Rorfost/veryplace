package com.veryplace.admin.internal.system;

import com.veryplace.admin.internal.system.TableSizes.TableSize;
import java.util.List;

/**
 * @param maxBytes what our plan allows
 * @param tables the largest is first
 */
record DatabaseResponse(long usedBytes, long maxBytes, List<TableSize> tables) {}
