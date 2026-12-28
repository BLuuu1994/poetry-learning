package com.gsw.bean;

import java.util.Collections;
import java.util.List;

/**
 * 通用分页模型：统一每页条数、总页数计算与页码收敛。
 */
public class PageBean<T> {
    private final List<T> list;
    private final long total;
    private final int pageSize;
    private final int page;

    public PageBean(List<T> list, long total, int page, int pageSize) {
        this.pageSize = pageSize > 0 ? pageSize : 10;
        int totalPages = (int) Math.max(1, (total + this.pageSize - 1) / this.pageSize);
        this.page = Math.min(Math.max(1, page), totalPages);
        this.list = list == null ? Collections.emptyList() : list;
        this.total = Math.max(0, total);
    }

    public List<T> getList() { return list; }
    public long getTotal() { return total; }
    public int getPageSize() { return pageSize; }
    public int getPage() { return page; }
    public int getTotalPages() { return (int) Math.max(1, (total + pageSize - 1) / pageSize); }
    public int getOffset() { return (page - 1) * pageSize; }
    public boolean isHasPrev() { return page > 1; }
    public boolean isHasNext() { return page < getTotalPages(); }
    public int getPrevPage() { return Math.max(1, page - 1); }
    public int getNextPage() { return Math.min(getTotalPages(), page + 1); }
}
