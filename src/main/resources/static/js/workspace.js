(() => {
    const api = window.AssetSphereApi;
    const root = document.getElementById('workspace-root');
    const dialog = document.getElementById('record-dialog');
    const dialogForm = document.getElementById('record-form');
    const toastRoot = document.getElementById('toast-container');
    const state = {
        user: null,
        roles: [],
        permissions: [],
        page: 'dashboard',
        rows: [],
        pageIndex: 0,
        query: '',
        filters: {},
        form: null,
        rowMaps: {},
        unread: 0,
        refreshTimer: null
    };

    const navGroups = [
        {
            label: 'Workspace', items: [
                ['dashboard', 'Overview', 'bi-grid-1x2', null],
                ['my-assets', 'My equipment', 'bi-laptop', {roles: ['EMPLOYEE']}]
            ]
        },
        {
            label: 'Inventory', items: [
                ['assets', 'Asset inventory', 'bi-pc-display', {permission: 'ASSET_READ', roles: ['SUPER_ADMIN']}],
                ['allocations', 'Assignments', 'bi-person-workspace', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['returns', 'Asset returns', 'bi-box-arrow-in-left', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['categories', 'Categories', 'bi-collection', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['brands', 'Brands', 'bi-bookmark-star', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['asset-models', 'Asset models', 'bi-cpu', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}]
            ]
        },
        {
            label: 'People & places', items: [
                ['employees', 'Employees', 'bi-people', {
                    permission: 'EMPLOYEE_ADMIN',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN']
                }],
                ['departments', 'Departments', 'bi-diagram-3', {roles: ['SUPER_ADMIN', 'IT_ADMIN']}],
                ['designations', 'Designations', 'bi-person-vcard', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['locations', 'Locations', 'bi-geo-alt', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}],
                ['vendors', 'Vendors', 'bi-building', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER', 'FINANCE_ADMIN']}]
            ]
        },
        {
            label: 'Operations', items: [
                ['maintenance', 'Maintenance', 'bi-wrench-adjustable', {
                    permission: 'MAINTENANCE_WRITE',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN']
                }],
                ['licenses', 'Software licenses', 'bi-key', {
                    permission: 'LICENSE_ADMIN',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN']
                }],
                ['warranty', 'Warranty & AMC', 'bi-shield-check', {
                    permission: 'REPORT_READ',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']
                }],
                ['procurement', 'Procurement', 'bi-cart3', {
                    permission: 'PROCUREMENT_REQUEST',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN', 'EMPLOYEE', 'FINANCE_ADMIN']
                }],
                ['approvals', 'Approvals', 'bi-clipboard2-check', {
                    permission: 'FINANCE_APPROVE',
                    roles: ['SUPER_ADMIN', 'FINANCE_ADMIN']
                }],
                ['purchase-orders', 'Purchase orders', 'bi-receipt', {
                    permission: 'FINANCE_APPROVE',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']
                }],
                ['depreciation', 'Depreciation', 'bi-graph-down-arrow', {
                    permission: 'DEPRECIATION_ADMIN',
                    roles: ['SUPER_ADMIN']
                }],
                ['disposals', 'Disposals', 'bi-trash3', {
                    permission: 'FINANCE_APPROVE',
                    roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER', 'FINANCE_ADMIN']
                }]
            ]
        },
        {
            label: 'Insights & settings', items: [
                ['reports', 'Reports & exports', 'bi-bar-chart-line', {
                    permission: 'REPORT_READ',
                    roles: ['SUPER_ADMIN']
                }],
                ['notifications', 'Notifications', 'bi-bell', {roles: ['SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN']}],
                ['audit-logs', 'Audit log', 'bi-journal-text', {permission: 'AUDIT_READ', roles: ['SUPER_ADMIN']}],
                ['users', 'Users & roles', 'bi-shield-lock', {roles: ['SUPER_ADMIN']}]
            ]
        }
    ];

    const pages = {
        dashboard: ['Dashboard', 'A current view of your company equipment and operations.'],
        'my-assets': ['My equipment', 'Equipment assigned to your employee account.'],
        assets: ['Asset inventory', 'Search and manage registered company equipment.'],
        allocations: ['Asset assignments', 'Assign available equipment and track active custody.'],
        returns: ['Asset returns', 'Review the recorded history of returned equipment.'],
        categories: ['Asset categories', 'Organize equipment into company categories.'],
        brands: ['Brands', 'Maintain the brand values used on asset records.'],
        'asset-models': ['Asset models', 'Maintain the model values used on asset records.'],
        employees: ['Employees', 'Manage employee records and their assigned equipment.'],
        departments: ['Departments', 'Manage the organization’s departments.'],
        designations: ['Designations', 'Maintain available employee designation values.'],
        locations: ['Locations', 'Maintain the locations used on asset records.'],
        vendors: ['Vendors', 'Manage suppliers and service providers.'],
        maintenance: ['Maintenance', 'Schedule service and close completed work.'],
        licenses: ['Software licenses', 'Track subscriptions, available seats and assignments.'],
        warranty: ['Warranty & AMC', 'Review upcoming asset and software coverage expirations.'],
        procurement: ['Procurement', 'Create requests and follow their approval status.'],
        approvals: ['Approvals', 'Review pending purchases and disposal requests.'],
        'purchase-orders': ['Purchase orders', 'Track orders created from approved requests.'],
        depreciation: ['Depreciation', 'Review asset book values and configure useful life.'],
        disposals: ['Asset disposal', 'Request disposal and follow the approval lifecycle.'],
        reports: ['Reports & exports', 'Download the reports provided by AssetSphere.'],
        notifications: ['Notifications', 'Review operational reminders and mark them as read.'],
        'audit-logs': ['Audit log', 'Review recorded user and system changes.'],
        users: ['User administration', 'Manage accounts, access roles and permissions.']
    };

    const permissionNames = ['ASSET_READ', 'ASSET_WRITE', 'ALLOCATION_WRITE', 'EMPLOYEE_ADMIN', 'MAINTENANCE_WRITE', 'LICENSE_ADMIN', 'PROCUREMENT_REQUEST', 'FINANCE_APPROVE', 'DEPRECIATION_ADMIN', 'REPORT_READ', 'AUDIT_READ'];
    const systemRoles = new Set(['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER', 'IT_SUPPORT', 'FINANCE_ADMIN', 'EMPLOYEE']);

    function hasRole(...names) {
        return names.some(name => state.roles.includes(name));
    }

    function hasPermission(name) {
        return state.permissions.includes(name) || state.permissions.includes('*') || hasRole('SUPER_ADMIN');
    }

    function allowed(rule) {
        if (!rule) return true;
        return (rule.roles && hasRole(...rule.roles)) || (rule.permission && hasPermission(rule.permission));
    }

    function canWriteAssets() {
        return hasPermission('ASSET_WRITE');
    }

    function escapeHtml(value) {
        return String(value ?? '').replace(/[&<>"']/g, char => ({
            '&': '&amp;',
            '<': '&lt;',
            '>': '&gt;',
            '"': '&quot;',
            "'": '&#39;'
        }[char]));
    }

    function titleCase(value) {
        return String(value ?? '—').replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, char => char.toUpperCase());
    }

    function shortDate(value) {
        if (!value) return '—';
        const date = new Date(value);
        return Number.isNaN(date.getTime()) ? escapeHtml(value) : new Intl.DateTimeFormat(undefined, {dateStyle: 'medium'}).format(date);
    }

    function money(value) {
        if (value === null || value === undefined || value === '') return '—';
        return new Intl.NumberFormat(undefined, {
            style: 'currency',
            currency: 'USD',
            maximumFractionDigits: 2
        }).format(Number(value));
    }

    function initials(name) {
        return String(name || 'W').split(/[\s@._-]+/).filter(Boolean).slice(0, 2).map(part => part[0].toUpperCase()).join('') || 'W';
    }

    function statusBadge(value) {
        if (value === true) value = 'ACTIVE';
        if (value === false) value = 'INACTIVE';
        const raw = String(value ?? 'UNKNOWN');
        return `<span class="badge-status ${escapeHtml(raw.toLowerCase())}">${escapeHtml(titleCase(raw))}</span>`;
    }

    function field(row, path) {
        return path.split('.').reduce((value, key) => value?.[key], row);
    }

    function safePath(id) {
        return encodeURIComponent(String(id));
    }

    function actionButton(action, id, icon, label, danger = false) {
        return `<button type="button" class="icon-button ${danger ? 'danger' : ''}" data-action="${escapeHtml(action)}" data-id="${escapeHtml(id)}" aria-label="${escapeHtml(label)}" title="${escapeHtml(label)}"><i class="bi ${escapeHtml(icon)}"></i></button>`;
    }

    function toast(message, kind = 'success') {
        const element = document.createElement('div');
        element.className = `workspace-toast ${kind === 'error' ? 'toast-error' : 'toast-success'}`;
        element.innerHTML = `<i class="bi ${kind === 'error' ? 'bi-exclamation-circle' : 'bi-check-circle'}"></i><span>${escapeHtml(message)}</span>`;
        toastRoot.append(element);
        window.setTimeout(() => element.remove(), 4200);
    }

    function showLoading(text = 'Loading records…') {
        return `<div class="loading-state"><span class="spinner-border spinner-border-sm me-2" role="status"></span>${escapeHtml(text)}</div>`;
    }

    function emptyState(title, text = 'Records will appear here when they are available.') {
        return `<div class="empty-state"><i class="bi bi-inbox"></i><strong>${escapeHtml(title)}</strong><span>${escapeHtml(text)}</span></div>`;
    }

    function errorState(error, retry = true) {
        return `<div class="error-state"><i class="bi bi-cloud-slash"></i><strong>We couldn’t load this information</strong><span>${escapeHtml(error?.message || 'Try again in a moment.')}</span>${retry ? '<div class="mt-3"><button class="btn btn-outline-primary btn-sm" data-action="retry">Try again</button></div>' : ''}</div>`;
    }

    function shell() {
        const groupHtml = navGroups.map(group => {
            const items = group.items.filter(item => allowed(item[3]));
            if (!items.length) return '';
            return `<div class="nav-group">${escapeHtml(group.label)}</div>${items.map(([id, label, icon]) => `<a class="side-link ${state.page === id ? 'active' : ''}" href="#${id}" data-page="${id}"><i class="bi ${icon}"></i><span>${escapeHtml(label)}</span>${id === 'notifications' && state.unread ? `<span class="badge rounded-pill bg-danger ms-auto">${state.unread}</span>` : ''}</a>`).join('')}`;
        }).join('');
        const title = pages[state.page]?.[0] || pages.dashboard[0];
        const primaryRole = state.roles[0] ? titleCase(state.roles[0]) : 'Member';
        root.innerHTML = `<div class="workspace-frame">
            <div class="mobile-backdrop" id="mobile-backdrop"></div>
            <aside class="sidebar" id="sidebar" aria-label="Main navigation">
                <a href="#dashboard" class="brand"><span class="brand-mark">W</span><span><span class="brand-name d-block">AssetSphere</span><span class="brand-caption">by Webkorps</span></span></a>
                <nav class="side-scroll">${groupHtml}</nav>
                <div class="sidebar-foot"><b>Webkorps AssetSphere</b>IT asset operations</div>
            </aside>
            <div class="main-column">
                <header class="topbar">
                    <button class="icon-button mobile-menu" data-action="menu" aria-label="Open navigation"><i class="bi bi-list fs-4"></i></button>
                    <div class="topbar-title"><div class="topbar-kicker">WORKSPACE</div><span id="topbar-page">${escapeHtml(title)}</span></div>
                    <div class="topbar-actions">
                        ${allowed({roles: ['SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN']}) ? `<a href="#notifications" class="icon-button notification-link" aria-label="Notifications"><i class="bi bi-bell fs-5"></i>${state.unread ? '<span class="notification-dot"></span>' : ''}</a>` : ''}
                        <div class="user-menu" id="user-menu">
                            <button type="button" class="user-chip" data-action="user-menu" aria-expanded="false"><span class="avatar">${escapeHtml(initials(state.user.username))}</span><span><span class="user-name d-block">${escapeHtml(state.user.username)}</span><span class="user-role d-block">${escapeHtml(primaryRole)}</span></span><i class="bi bi-chevron-down ms-1 small"></i></button>
                            <div class="user-popover"><button type="button" data-action="change-password"><i class="bi bi-key me-2"></i>Change password</button><button type="button" data-action="logout"><i class="bi bi-box-arrow-right me-2"></i>Sign out</button></div>
                        </div>
                    </div>
                </header>
                <main class="workspace-content" id="page-root" tabindex="-1">${showLoading()}</main>
            </div>
        </div>`;
        root.querySelectorAll('[data-page]').forEach(link => link.addEventListener('click', closeMobileMenu));
        document.getElementById('mobile-backdrop').addEventListener('click', closeMobileMenu);
    }

    function closeMobileMenu() {
        document.getElementById('sidebar')?.classList.remove('open');
        document.getElementById('mobile-backdrop')?.classList.remove('show');
    }

    function heading(title, subtitle, buttons = '') {
        return `<div class="page-heading"><div><div class="eyebrow">WEBKORPS · ASSET OPERATIONS</div><h1>${escapeHtml(title)}</h1><p>${escapeHtml(subtitle)}</p></div><div class="heading-actions">${buttons}</div></div>`;
    }

    function panel(title, body, subtitle = '') {
        return `<section class="panel"><div class="panel-head"><div><h2>${escapeHtml(title)}</h2>${subtitle ? `<p>${escapeHtml(subtitle)}</p>` : ''}</div></div>${body}</section>`;
    }

    function statCard(label, value, icon, tone = '') {
        return `<article class="metric-card ${tone ? `metric-${tone}` : ''}"><span class="metric-icon"><i class="bi ${icon}"></i></span><div class="metric-label">${escapeHtml(label)}</div><div class="metric-value">${escapeHtml(value)}</div></article>`;
    }

    function tableHtml(rows, columns, options = {}) {
        const group = options.group || state.page;
        state.rowMaps[group] = rows;
        state.rows = rows;
        const body = rows.map((row, index) => {
            const key = row.id ?? row.assetId ?? row.orderNumber ?? index;
            row.__uiKey = String(key);
            const cells = columns.map(column => {
                const value = column.render ? column.render(row) : field(row, column.key);
                return `<td>${value === null || value === undefined || value === '' ? '<span class="text-muted">—</span>' : value}</td>`;
            }).join('');
            const actionHtml = options.actions ? options.actions(row).join('') : '';
            return `<tr data-row="${escapeHtml(key)}" data-group="${escapeHtml(group)}">${cells}${options.actions ? `<td><div class="table-actions">${actionHtml}</div></td>` : ''}</tr>`;
        }).join('');
        if (!rows.length) return emptyState(options.emptyTitle || 'No records found', options.emptyText || 'Try changing your filters or create a new record.');
        return `<div class="table-wrap"><table class="data-table"><thead><tr>${columns.map(column => `<th>${escapeHtml(column.label)}</th>`).join('')}${options.actions ? '<th class="text-end">Actions</th>' : ''}</tr></thead><tbody>${body}</tbody></table></div>`;
    }

    function rowById(id, group = state.page) {
        const rows = state.rowMaps[group] || state.rows;
        return rows.find((row, index) => String(row.id ?? row.assetId ?? row.orderNumber ?? index) === String(id));
    }

    function pagination(info) {
        if (!info || typeof info.totalPages !== 'number' || info.totalPages < 2) return '';
        const current = info.number ?? state.pageIndex;
        return `<div class="pagination-bar"><span>${Number(info.totalElements || 0).toLocaleString()} records · page ${current + 1} of ${info.totalPages}</span><div class="pagination-actions"><button class="btn btn-light btn-sm" data-action="page-prev" ${current <= 0 ? 'disabled' : ''}>Previous</button><button class="btn btn-light btn-sm" data-action="page-next" ${current >= info.totalPages - 1 ? 'disabled' : ''}>Next</button></div></div>`;
    }

    function pageTitle(id = state.page) {
        return pages[id] || ['Workspace', ''];
    }

    function setPageContent(html) {
        const target = document.getElementById('page-root');
        if (target) target.innerHTML = html;
    }

    function pathForCatalog(key) {
        return ({
            brands: 'brands',
            'asset-models': 'asset-models',
            designations: 'designations',
            locations: 'locations'
        })[key];
    }

    const formSchemas = {
        department: {
            title: 'Department', endpoint: '/departments', fields: [
                {name: 'name', label: 'Department name', required: true, max: 160}, {
                    name: 'description',
                    label: 'Description',
                    type: 'textarea',
                    max: 500,
                    full: true
                }
            ], build: v => ({name: v.name, description: v.description || null})
        },
        employee: {
            title: 'Employee',
            endpoint: '/employees',
            fields: [
                {name: 'employeeNumber', label: 'Employee number', required: true, max: 80}, {
                    name: 'fullName',
                    label: 'Full name',
                    required: true,
                    max: 255
                },
                {name: 'email', label: 'Work email', type: 'email', max: 255},
                {
                    name: 'departmentId',
                    label: 'Department',
                    type: 'select',
                    options: '/departments',
                    value: 'id',
                    text: 'name',
                    blank: 'No department'
                },
                {
                    name: 'designation',
                    label: 'Designation',
                    type: 'catalog-select',
                    catalog: 'designations',
                    blank: 'Choose a designation'
                }
            ],
            build: v => ({
                employeeNumber: v.employeeNumber,
                fullName: v.fullName,
                email: v.email || null,
                designation: v.designation || null,
                departmentId: v.departmentId ? Number(v.departmentId) : null
            })
        },
        category: {
            title: 'Asset category', endpoint: '/asset-categories', fields: [
                {name: 'name', label: 'Category name', required: true, max: 160}, {
                    name: 'description',
                    label: 'Description',
                    type: 'textarea',
                    max: 500,
                    full: true
                }
            ], build: v => ({name: v.name, description: v.description || null})
        },
        catalog: {
            title: 'Catalog value', fields: [
                {name: 'name', label: 'Name', required: true, max: 160}, {
                    name: 'description',
                    label: 'Description',
                    type: 'textarea',
                    max: 500,
                    full: true
                }
            ], build: v => ({name: v.name, description: v.description || null})
        },
        vendor: {
            title: 'Vendor',
            endpoint: '/vendors',
            fields: [
                {name: 'name', label: 'Vendor name', required: true, max: 180}, {
                    name: 'contactName',
                    label: 'Contact name',
                    max: 180
                },
                {name: 'email', label: 'Email', type: 'email', max: 255}, {name: 'phone', label: 'Phone', max: 50},
                {name: 'address', label: 'Address', type: 'textarea', max: 500, full: true}
            ],
            build: v => ({
                name: v.name,
                contactName: v.contactName || null,
                email: v.email || null,
                phone: v.phone || null,
                address: v.address || null
            })
        },
        asset: {
            title: 'Asset',
            endpoint: '/assets',
            fields: [
                {name: 'assetTag', label: 'Asset tag', required: true, max: 40}, {
                    name: 'name',
                    label: 'Asset name',
                    required: true,
                    max: 255
                },
                {name: 'category', label: 'Category', required: true, max: 120}, {
                    name: 'brand',
                    label: 'Brand',
                    max: 120
                },
                {name: 'model', label: 'Model', max: 120}, {name: 'serialNumber', label: 'Serial number', max: 160},
                {name: 'vendor', label: 'Vendor', max: 255}, {name: 'location', label: 'Location', max: 255},
                {name: 'purchaseDate', label: 'Purchase date', type: 'date'}, {
                    name: 'purchasePrice',
                    label: 'Purchase price',
                    type: 'number',
                    min: 0,
                    step: '0.01',
                    required: true
                },
                {name: 'warrantyEnd', label: 'Warranty end', type: 'date'}, {
                    name: 'amcProvider',
                    label: 'AMC provider',
                    max: 255
                },
                {name: 'amcContract', label: 'AMC contract', max: 255}, {
                    name: 'amcEnd',
                    label: 'AMC end',
                    type: 'date'
                },
                {name: 'usefulLifeYears', label: 'Useful life (years)', type: 'number', min: 1, required: true},
                {name: 'residualValue', label: 'Residual value', type: 'number', min: 0, step: '0.01'}
            ],
            build: v => ({
                assetTag: v.assetTag,
                name: v.name,
                category: v.category,
                brand: v.brand || null,
                model: v.model || null,
                serialNumber: v.serialNumber || null,
                vendor: v.vendor || null,
                location: v.location || null,
                purchaseDate: v.purchaseDate || null,
                purchasePrice: Number(v.purchasePrice),
                warrantyEnd: v.warrantyEnd || null,
                amcProvider: v.amcProvider || null,
                amcContract: v.amcContract || null,
                amcEnd: v.amcEnd || null,
                usefulLifeYears: Number(v.usefulLifeYears),
                residualValue: v.residualValue === '' ? 0 : Number(v.residualValue)
            })
        },
        license: {
            title: 'Software license',
            endpoint: '/licenses',
            fields: [
                {name: 'softwareName', label: 'Software name', required: true}, {
                    name: 'vendor',
                    label: 'Vendor',
                    required: true
                },
                {name: 'licenseKeyRef', label: 'License reference', max: 255}, {
                    name: 'totalSeats',
                    label: 'Total seats',
                    type: 'number',
                    min: 1,
                    required: true
                },
                {name: 'expiryDate', label: 'Expiry date', type: 'date'}
            ],
            build: v => ({
                softwareName: v.softwareName,
                vendor: v.vendor,
                licenseKeyRef: v.licenseKeyRef || null,
                totalSeats: Number(v.totalSeats),
                expiryDate: v.expiryDate || null
            })
        },
        licenseAssignment: {
            title: 'Assign a license seat', endpoint: '/licenses/assignments', fields: [
                {
                    name: 'licenseId',
                    label: 'License',
                    type: 'async-select',
                    required: true,
                    load: async () => (await api.data('/licenses') || []).map(item => ({
                        value: item.id,
                        label: `${item.softwareName} · ${item.usedSeats}/${item.totalSeats} seats`
                    }))
                },
                {
                    name: 'employeeId',
                    label: 'Active employee',
                    type: 'async-select',
                    required: true,
                    load: async () => (await api.data('/employees', {active: true}) || []).map(item => ({
                        value: item.employeeNumber,
                        label: `${item.fullName} · ${item.employeeNumber}`
                    }))
                }
            ], build: v => ({licenseId: Number(v.licenseId), employeeId: v.employeeId})
        },
        allocation: {
            title: 'Assign an asset',
            endpoint: '/allocations',
            fields: [
                {
                    name: 'assetId', label: 'Available asset', type: 'async-select', required: true, load: async () => {
                        const page = await api.data('/assets', {
                            status: 'AVAILABLE',
                            page: 0,
                            size: 100,
                            sortBy: 'createdAt',
                            direction: 'DESC'
                        });
                        return (page?.content || []).map(item => ({
                            value: item.id,
                            label: `${item.assetTag} · ${item.name}`
                        }));
                    }
                },
                {
                    name: 'employeeId',
                    label: 'Active employee',
                    type: 'async-select',
                    required: true,
                    load: async () => (await api.data('/employees', {active: true}) || []).map(item => ({
                        value: item.employeeNumber,
                        label: `${item.fullName} · ${item.employeeNumber}`
                    }))
                },
                {name: 'expectedReturnDate', label: 'Expected return', type: 'date'}, {
                    name: 'remarks',
                    label: 'Assignment notes',
                    type: 'textarea',
                    full: true
                }
            ],
            build: v => ({
                assetId: Number(v.assetId),
                employeeId: v.employeeId,
                expectedReturnDate: v.expectedReturnDate || null,
                remarks: v.remarks || null
            })
        },
        return: {
            title: 'Record an asset return', endpoint: '/returns', fields: [
                {name: 'allocationId', label: 'Assignment ID', type: 'hidden', required: true},
                {
                    name: 'condition',
                    label: 'Return condition',
                    type: 'select',
                    required: true,
                    options: [['GOOD', 'Good'], ['DAMAGED', 'Damaged'], ['LOST', 'Lost']]
                },
                {name: 'remarks', label: 'Return notes', type: 'textarea', full: true}
            ], build: v => ({allocationId: Number(v.allocationId), condition: v.condition, remarks: v.remarks || null})
        },
        maintenance: {
            title: 'Schedule maintenance',
            endpoint: '/maintenance',
            fields: [
                {
                    name: 'assetId',
                    label: 'Available or damaged asset',
                    type: 'async-select',
                    required: true,
                    load: async () => {
                        const [available, damaged] = await Promise.all([
                            api.data('/assets', {status: 'AVAILABLE', page: 0, size: 100}),
                            api.data('/assets', {status: 'DAMAGED', page: 0, size: 100})
                        ]);
                        return [...(available?.content || []), ...(damaged?.content || [])].map(item => ({
                            value: item.id,
                            label: `${item.assetTag} · ${item.name} (${titleCase(item.status)})`
                        }));
                    }
                },
                {
                    name: 'maintenanceType',
                    label: 'Maintenance type',
                    type: 'select',
                    required: true,
                    options: [['REPAIR', 'Repair'], ['PREVENTIVE', 'Preventive'], ['INSPECTION', 'Inspection']]
                },
                {
                    name: 'scheduledDate',
                    label: 'Scheduled date',
                    type: 'date',
                    required: true
                }, {name: 'serviceProvider', label: 'Service provider', max: 255},
                {name: 'cost', label: 'Estimated cost', type: 'number', min: 0, step: '0.01'}, {
                    name: 'description',
                    label: 'Work description',
                    type: 'textarea',
                    full: true
                }
            ],
            build: v => ({
                assetId: Number(v.assetId),
                maintenanceType: v.maintenanceType,
                scheduledDate: v.scheduledDate,
                serviceProvider: v.serviceProvider || null,
                cost: v.cost === '' ? null : Number(v.cost),
                description: v.description || null
            })
        },
        purchaseRequest: {
            title: 'New purchase request',
            endpoint: '/purchase-requests',
            fields: [
                {
                    name: 'description',
                    label: 'What do you need?',
                    type: 'textarea',
                    required: true,
                    full: true
                }, {name: 'vendor', label: 'Preferred vendor', max: 255},
                {name: 'quantity', label: 'Quantity', type: 'number', min: 1, required: true}, {
                    name: 'estimatedCost',
                    label: 'Estimated total cost',
                    type: 'number',
                    min: 0,
                    step: '0.01'
                }
            ],
            build: v => ({
                description: v.description,
                vendor: v.vendor || null,
                quantity: Number(v.quantity),
                estimatedCost: v.estimatedCost === '' ? null : Number(v.estimatedCost)
            })
        },
        receive: {
            title: 'Receive purchase order', endpoint: 'receive', fields: [
                {name: 'category', label: 'Asset category', required: true, max: 120}, {
                    name: 'location',
                    label: 'Storage location',
                    required: true,
                    max: 255
                }
            ], build: v => ({category: v.category, location: v.location})
        },
        disposal: {
            title: 'Request asset disposal',
            endpoint: '/disposals',
            fields: [
                {
                    name: 'assetId', label: 'Retired asset', type: 'async-select', required: true, load: async () => {
                        const page = await api.data('/assets', {status: 'RETIRED', page: 0, size: 100});
                        return (page?.content || []).map(item => ({
                            value: item.id,
                            label: `${item.assetTag} · ${item.name}`
                        }));
                    }
                },
                {name: 'reason', label: 'Reason', type: 'textarea', required: true, full: true}, {
                    name: 'method',
                    label: 'Disposal method',
                    max: 100
                },
                {name: 'disposalDate', label: 'Disposal date', type: 'date'}, {
                    name: 'recoveryValue',
                    label: 'Recovery value',
                    type: 'number',
                    min: 0,
                    step: '0.01'
                }
            ],
            build: v => ({
                assetId: Number(v.assetId),
                reason: v.reason,
                method: v.method || null,
                disposalDate: v.disposalDate || null,
                recoveryValue: v.recoveryValue === '' ? null : Number(v.recoveryValue)
            })
        },
    };

    function roleFormSchema() {
        return {
            title: 'Role', fields: [
                {
                    name: 'name',
                    label: 'Role name',
                    required: true,
                    pattern: '[A-Z][A-Z0-9_]{2,79}',
                    max: 80,
                    help: 'Use uppercase letters, numbers and underscores.'
                },
                {name: 'description', label: 'Description', max: 255},
                {
                    name: 'permissions',
                    label: 'Permissions',
                    type: 'async-multiple',
                    full: true,
                    load: async () => (await api.data('/permissions') || []).map(item => ({
                        value: item,
                        label: titleCase(item)
                    }))
                }
            ], build: v => ({name: v.name, description: v.description || null, permissions: v.permissions || []})
        };
    }

    function userCreateSchema() {
        return {
            title: 'Create a user', fields: [
                {name: 'username', label: 'Username', required: true, min: 3, max: 80}, {
                    name: 'email',
                    label: 'Email',
                    type: 'email',
                    required: true,
                    max: 255
                },
                {name: 'password', label: 'Temporary password', type: 'password', required: true, min: 12, max: 100},
                {name: 'roles', label: 'Roles', type: 'async-multiple', required: true, load: roleOptions}
            ], build: v => ({username: v.username, email: v.email, password: v.password, roles: v.roles || []})
        };
    }

    function userUpdateSchema() {
        return {
            title: 'Update user', fields: [
                {name: 'email', label: 'Email', type: 'email', required: true, max: 255},
                {name: 'roles', label: 'Roles', type: 'async-multiple', required: true, load: roleOptions},
                {
                    name: 'password',
                    label: 'New password (optional)',
                    type: 'password',
                    min: 12,
                    max: 100,
                    help: 'Leave blank to keep the current password.'
                }
            ], build: v => ({email: v.email, roles: v.roles || [], ...(v.password ? {password: v.password} : {})})
        };
    }

    function roleOptions() {
        return api.data('/roles').then(items => (items || []).map(item => ({value: item.name, label: item.name})));
    }

    function userPasswordSchema() {
        return {
            title: 'Reset user password',
            fields: [{name: 'password', label: 'New password', type: 'password', required: true, min: 12, max: 100}],
            build: v => ({password: v.password})
        };
    }

    function statusSchema() {
        return {
            title: 'Change asset status',
            fields: [{
                name: 'status',
                label: 'New status',
                type: 'select',
                required: true,
                options: [['AVAILABLE', 'Available'], ['ALLOCATED', 'Allocated'], ['UNDER_MAINTENANCE', 'Under maintenance'], ['DAMAGED', 'Damaged'], ['LOST', 'Lost'], ['RETIRED', 'Retired'], ['DISPOSED', 'Disposed']]
            }],
            build: v => ({status: v.status})
        };
    }

    function depreciationSchema() {
        return {
            title: 'Depreciation settings',
            fields: [{
                name: 'usefulLifeYears',
                label: 'Useful life (years)',
                type: 'number',
                min: 1,
                required: true
            }, {name: 'residualValue', label: 'Residual value', type: 'number', min: 0, step: '0.01', required: true}],
            build: v => ({usefulLifeYears: Number(v.usefulLifeYears), residualValue: Number(v.residualValue)})
        };
    }

    async function catalogOptions(type) {
        const values = await api.data(`/${type}`);
        return (values || []).map(item => ({value: item.name, label: item.name}));
    }

    function catalogPathFor(page) {
        return page === 'brands' ? 'brands' : page === 'asset-models' ? 'asset-models' : page;
    }

    function configForPage(id) {
        const catalog = ['brands', 'asset-models', 'designations', 'locations'].includes(id);
        return {
            endpoint: catalog ? `/${catalogPathFor(id)}` : ({
                categories: '/asset-categories',
                employees: '/employees',
                departments: '/departments',
                vendors: '/vendors',
                users: '/users',
                'purchase-orders': '/purchase-orders',
                'license-assignments': '/license-assignments'
            })[id],
            catalog,
            type: catalog ? 'catalog' : ({
                categories: 'category',
                employees: 'employee',
                departments: 'department',
                vendors: 'vendor',
                users: 'user',
                licenses: 'license',
                assets: 'asset'
            })[id]
        };
    }

    const columns = {
        assets: [
            {
                label: 'Asset',
                render: row => `<span class="cell-primary">${escapeHtml(row.assetTag)}</span><div class="cell-secondary">${escapeHtml(row.name)}</div>`
            },
            {label: 'Category', key: 'category'}, {
                label: 'Brand / model',
                render: row => `${escapeHtml(row.brand || '—')}<div class="cell-secondary">${escapeHtml(row.model || '')}</div>`
            },
            {label: 'Status', render: row => statusBadge(row.status)}, {
                label: 'Location',
                key: 'location'
            }, {label: 'Purchase price', render: row => money(row.purchasePrice)}
        ],
        categories: [{label: 'Category', key: 'name'}, {label: 'Description', key: 'description'}, {
            label: 'Status',
            render: row => statusBadge(row.active)
        }],
        catalog: [{label: 'Name', key: 'name'}, {label: 'Description', key: 'description'}, {
            label: 'Status',
            render: row => statusBadge(row.active)
        }],
        departments: [{label: 'Department', key: 'name'}, {label: 'Description', key: 'description'}, {
            label: 'Status',
            render: row => statusBadge(row.active)
        }],
        employees: [
            {
                label: 'Employee',
                render: row => `<span class="cell-primary">${escapeHtml(row.fullName)}</span><div class="cell-secondary">${escapeHtml(row.employeeNumber)}</div>`
            },
            {label: 'Email', key: 'email'}, {label: 'Department', key: 'departmentId'}, {
                label: 'Designation',
                key: 'designation'
            }, {label: 'Status', render: row => statusBadge(row.active)}
        ],
        vendors: [
            {
                label: 'Vendor',
                render: row => `<span class="cell-primary">${escapeHtml(row.name)}</span><div class="cell-secondary">${escapeHtml(row.contactName || '')}</div>`
            },
            {label: 'Email', key: 'email'}, {label: 'Phone', key: 'phone'}, {
                label: 'Address',
                key: 'address'
            }, {label: 'Status', render: row => statusBadge(row.active)}
        ],
        allocations: [
            {
                label: 'Assignment',
                render: row => `<span class="cell-primary">#${escapeHtml(row.id)}</span><div class="cell-secondary">Asset ID ${escapeHtml(row.assetId)}</div>`
            },
            {
                label: 'Employee',
                render: row => `<span class="cell-primary">${escapeHtml(row.employeeName)}</span><div class="cell-secondary">${escapeHtml(row.employeeId)}</div>`
            },
            {label: 'Assigned', render: row => shortDate(row.allocationDate)}, {
                label: 'Expected return',
                render: row => shortDate(row.expectedReturnDate)
            },
            {label: 'Status', render: row => statusBadge(row.active ? 'ACTIVE' : 'RETURNED')}
        ],
        returns: [
            {
                label: 'Assignment',
                render: row => `<span class="cell-primary">#${escapeHtml(row.id)}</span><div class="cell-secondary">Asset ID ${escapeHtml(row.assetId)}</div>`
            },
            {
                label: 'Employee',
                render: row => `<span class="cell-primary">${escapeHtml(row.employeeName)}</span><div class="cell-secondary">${escapeHtml(row.employeeId)}</div>`
            },
            {label: 'Returned', render: row => shortDate(row.actualReturnDate)}, {
                label: 'Condition',
                render: row => statusBadge(row.returnCondition)
            }, {label: 'Notes', key: 'remarks'}
        ],
        maintenance: [
            {
                label: 'Work item',
                render: row => `<span class="cell-primary">${escapeHtml(titleCase(row.maintenanceType))}</span><div class="cell-secondary">Asset ID ${escapeHtml(row.assetId)}</div>`
            },
            {label: 'Provider', key: 'serviceProvider'}, {
                label: 'Scheduled',
                render: row => shortDate(row.scheduledDate)
            },
            {label: 'Completed', render: row => shortDate(row.completedDate)}, {
                label: 'Cost',
                render: row => money(row.cost)
            }, {label: 'Status', render: row => statusBadge(row.status)}
        ],
        licenses: [
            {
                label: 'Software',
                render: row => `<span class="cell-primary">${escapeHtml(row.softwareName)}</span><div class="cell-secondary">${escapeHtml(row.vendor || '')}</div>`
            },
            {
                label: 'Seats',
                render: row => `<span class="cell-primary">${Number(row.usedSeats || 0)} / ${Number(row.totalSeats || 0)}</span><div class="cell-secondary">${Math.max(0, Number(row.totalSeats || 0) - Number(row.usedSeats || 0))} available</div>`
            },
            {label: 'Expiry', render: row => shortDate(row.expiryDate)}, {label: 'License ref', key: 'licenseKeyRef'}
        ],
        licenseAssignments: [
            {
                label: 'Employee',
                render: row => `<span class="cell-primary">${escapeHtml(row.employeeName)}</span><div class="cell-secondary">${escapeHtml(row.employeeId)}</div>`
            },
            {label: 'License ID', key: 'licenseId'}, {label: 'Assigned', render: row => shortDate(row.assignedOn)},
            {label: 'Released', render: row => row.releasedOn ? shortDate(row.releasedOn) : statusBadge('ACTIVE')}
        ],
        requests: [
            {
                label: 'Request',
                render: row => `<span class="cell-primary">#${escapeHtml(row.id)}</span><div class="cell-secondary">${escapeHtml(row.description)}</div>`
            },
            {label: 'Requester', key: 'requestedBy'}, {label: 'Vendor', key: 'vendor'}, {
                label: 'Quantity',
                key: 'quantity'
            },
            {label: 'Estimate', render: row => money(row.estimatedCost)}, {
                label: 'Status',
                render: row => statusBadge(row.status)
            }, {label: 'Submitted', render: row => shortDate(row.createdAt)}
        ],
        purchaseOrders: [
            {label: 'Order', key: 'orderNumber'}, {label: 'Request ID', key: 'requestId'}, {
                label: 'Vendor',
                key: 'vendor'
            },
            {label: 'Status', render: row => statusBadge(row.status)}, {
                label: 'Ordered',
                render: row => shortDate(row.orderedAt)
            }, {label: 'Received', render: row => shortDate(row.receivedAt)}
        ],
        disposals: [
            {label: 'Asset ID', key: 'assetId'}, {label: 'Reason', key: 'reason'}, {label: 'Method', key: 'method'},
            {label: 'Date', render: row => shortDate(row.disposalDate)}, {
                label: 'Recovery',
                render: row => money(row.recoveryValue)
            },
            {label: 'Status', render: row => statusBadge(row.status)}, {label: 'Approved by', key: 'approvedBy'}
        ],
        warranty: [
            {label: 'Coverage', render: row => statusBadge(row.type)}, {label: 'Asset / software', key: 'item'},
            {label: 'Expires on', render: row => shortDate(row.expiresOn)}, {
                label: 'Days remaining',
                render: row => `<span class="cell-primary">${escapeHtml(row.daysRemaining)}</span>`
            }
        ],
        depreciation: [
            {
                label: 'Asset',
                render: row => `<span class="cell-primary">${escapeHtml(row.assetTag)}</span><div class="cell-secondary">${escapeHtml(row.name)}</div>`
            },
            {label: 'Original cost', render: row => money(row.purchasePrice)}, {
                label: 'Residual value',
                render: row => money(row.residualValue)
            },
            {
                label: 'Current book value',
                render: row => `<span class="cell-primary">${money(row.bookValue)}</span>`
            }, {label: 'Valued as of', render: row => shortDate(row.asOf)}
        ],
        notifications: [
            {
                label: 'Notification',
                render: row => `<span class="cell-primary">${escapeHtml(row.message)}</span><div class="cell-secondary">${escapeHtml(row.recipient || 'Company')}</div>`
            },
            {label: 'Status', render: row => statusBadge(row.readFlag ? 'READ' : 'UNREAD')}, {
                label: 'Received',
                render: row => shortDate(row.createdAt)
            }
        ],
        audit: [
            {label: 'User', key: 'username'}, {label: 'Action', render: row => statusBadge(row.action)},
            {label: 'Module', key: 'entityType'}, {label: 'Record ID', key: 'entityId'}, {
                label: 'Time',
                render: row => shortDate(row.createdAt)
            }
        ],
        users: [
            {
                label: 'Account',
                render: row => `<span class="cell-primary">${escapeHtml(row.username)}</span><div class="cell-secondary">${escapeHtml(row.id)}</div>`
            },
            {label: 'Email', key: 'email'}, {
                label: 'Roles',
                render: row => (row.roles || []).map(statusBadge).join(' ')
            }, {label: 'Status', render: row => statusBadge(row.active)}
        ],
        roles: [
            {label: 'Role', key: 'name'}, {label: 'Description', key: 'description'},
            {
                label: 'Permissions',
                render: row => escapeHtml((row.permissions || []).map(titleCase).join(', ') || 'No permissions')
            }
        ]
    };

    function topButton(action, text, icon = 'bi-plus-lg', kind = 'primary') {
        return `<button type="button" class="btn btn-${kind}" data-action="${escapeHtml(action)}"><i class="bi ${icon} me-1"></i>${escapeHtml(text)}</button>`;
    }

    function toolSearch(placeholder = 'Search records') {
        return `<form class="toolbar" data-form-action="search"><input class="form-control search-control" name="q" placeholder="${escapeHtml(placeholder)}" value="${escapeHtml(state.query)}"><button class="btn btn-light" type="submit"><i class="bi bi-search me-1"></i>Search</button>${state.query ? '<button class="btn btn-light" type="button" data-action="clear-search">Clear</button>' : ''}</form>`;
    }

    function rowActionsFor(page, row) {
        const actions = [];
        if (page === 'assets') {
            actions.push(actionButton('asset-details', row.id, 'bi-eye', 'View details'));
            actions.push(actionButton('asset-history', row.id, 'bi-clock-history', 'View asset history'));
            if (canWriteAssets()) {
                actions.push(actionButton('edit-asset', row.id, 'bi-pencil', 'Edit asset'));
                actions.push(actionButton('asset-status', row.id, 'bi-arrow-left-right', 'Change status'));
            }
            if (hasPermission('DEPRECIATION_ADMIN')) actions.push(actionButton('asset-depreciation', row.id, 'bi-graph-down-arrow', 'Set depreciation'));
        }
        if (page === 'departments' && (hasRole('SUPER_ADMIN', 'IT_ADMIN'))) {
            actions.push(actionButton('edit-department', row.id, 'bi-pencil', 'Edit department'));
            actions.push(actionButton('toggle-department', row.id, row.active ? 'bi-pause-circle' : 'bi-play-circle', row.active ? 'Deactivate' : 'Activate'));
        }
        if (page === 'categories' && hasRole('SUPER_ADMIN', 'IT_ADMIN')) {
            actions.push(actionButton('edit-category', row.id, 'bi-pencil', 'Edit category'));
            actions.push(actionButton('toggle-category', row.id, row.active ? 'bi-pause-circle' : 'bi-play-circle', row.active ? 'Deactivate' : 'Activate'));
        }
        if (page === 'employees') {
            actions.push(actionButton('employee-assets', row.id, 'bi-laptop', 'View assigned equipment'));
            actions.push(actionButton('employee-history', row.id, 'bi-clock-history', 'View assignment history'));
            if (hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('EMPLOYEE_ADMIN')) {
                actions.push(actionButton('edit-employee', row.id, 'bi-pencil', 'Edit employee'));
                actions.push(actionButton('toggle-employee', row.id, row.active ? 'bi-person-dash' : 'bi-person-check', row.active ? 'Deactivate' : 'Activate'));
            }
        }
        if (page === 'vendors' && (hasRole('SUPER_ADMIN', 'IT_ADMIN', 'FINANCE_ADMIN'))) {
            actions.push(actionButton('edit-vendor', row.id, 'bi-pencil', 'Edit vendor'));
            actions.push(actionButton('toggle-vendor', row.id, row.active ? 'bi-pause-circle' : 'bi-play-circle', row.active ? 'Deactivate' : 'Activate'));
        }
        if (['brands', 'asset-models', 'designations', 'locations'].includes(page) && hasRole('SUPER_ADMIN', 'IT_ADMIN')) {
            actions.push(actionButton('edit-catalog', row.id, 'bi-pencil', 'Edit value'));
            actions.push(actionButton('delete-catalog', row.id, 'bi-trash3', 'Deactivate value', true));
        }
        if (page === 'allocations' && row.active && hasRole('SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER')) actions.push(actionButton('allocation-return', row.id, 'bi-box-arrow-in-left', 'Record return'));
        if (page === 'maintenance' && row.status === 'SCHEDULED' && (hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('MAINTENANCE_WRITE'))) {
            actions.push(actionButton('maintenance-complete', row.id, 'bi-check2-circle', 'Mark complete'));
            actions.push(actionButton('maintenance-cancel', row.id, 'bi-x-circle', 'Cancel work', true));
        }
        if (page === 'licenses' && (hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('LICENSE_ADMIN'))) actions.push(actionButton('edit-license', row.id, 'bi-pencil', 'Edit license'));
        if (page === 'license-assignments' && !row.releasedOn && (hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('LICENSE_ADMIN'))) actions.push(actionButton('release-license', row.id, 'bi-box-arrow-up-right', 'Release seat'));
        if (page === 'procurement' || page === 'approvals') {
            if (row.status === 'PENDING' && hasRole('SUPER_ADMIN', 'FINANCE_ADMIN')) {
                actions.push(actionButton('approve-purchase', row.id, 'bi-check-lg', 'Approve request'));
                actions.push(actionButton('reject-purchase', row.id, 'bi-x-lg', 'Reject request', true));
            }
            if (row.status === 'APPROVED' && hasRole('SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER')) actions.push(actionButton('receive-purchase', row.id, 'bi-box-seam', 'Receive order'));
        }
        if (page === 'disposals' && row.status === 'PENDING' && hasRole('SUPER_ADMIN', 'FINANCE_ADMIN')) {
            actions.push(actionButton('approve-disposal', row.id, 'bi-check-lg', 'Approve disposal'));
            actions.push(actionButton('reject-disposal', row.id, 'bi-x-lg', 'Reject disposal', true));
        }
        if (page === 'depreciation' && hasPermission('DEPRECIATION_ADMIN')) actions.push(actionButton('asset-depreciation', row.assetId, 'bi-sliders', 'Configure depreciation'));
        if (page === 'notifications' && !row.readFlag) actions.push(actionButton('mark-read', row.id, 'bi-check2', 'Mark as read'));
        if (page === 'users' && hasRole('SUPER_ADMIN')) {
            actions.push(actionButton('edit-user', row.id, 'bi-pencil', 'Edit user'));
            actions.push(actionButton('reset-user-password', row.id, 'bi-key', 'Reset password'));
            actions.push(actionButton('toggle-user', row.id, row.active ? 'bi-person-dash' : 'bi-person-check', row.active ? 'Deactivate' : 'Activate', row.active));
        }
        if (page === 'roles' && hasRole('SUPER_ADMIN')) {
            actions.push(actionButton('edit-role', row.name, 'bi-pencil', 'Edit role'));
            actions.push(actionButton('role-permissions', row.name, 'bi-shield-check', 'Edit permissions'));
            if (!systemRoles.has(row.name)) actions.push(actionButton('delete-role', row.name, 'bi-trash3', 'Delete role', true));
        }
        return actions;
    }

    async function renderResource(page, config) {
        const [title, subtitle] = pageTitle(page);
        const canCreate = config.create && config.create.allowed();
        const headingButton = canCreate ? topButton('new:' + config.create.kind, config.create.label || 'Add record') : '';
        setPageContent(`${heading(title, subtitle, headingButton)}<div id="resource-body">${showLoading()}</div>`);
        const body = document.getElementById('resource-body');
        try {
            let query = config.query ? config.query() : undefined;
            let result = await api.data(config.endpoint, query);
            let pageInfo = null;
            let rows = Array.isArray(result) ? result : [];
            if (result && Array.isArray(result.content)) {
                rows = result.content;
                pageInfo = result;
            }
            if (config.transform) rows = config.transform(rows);
            const controls = config.toolbar ? config.toolbar() : '';
            const table = tableHtml(rows, config.columns, {
                actions: config.actions ?? (config.actions === false ? null : row => rowActionsFor(page, row)),
                emptyTitle: config.emptyTitle,
                emptyText: config.emptyText
            });
            body.innerHTML = `${controls}${panel(config.panelTitle || title, table, config.panelSubtitle || '')}${pagination(pageInfo)}`;
            state.rows = rows;
        } catch (error) {
            body.innerHTML = errorState(error);
        }
    }

    async function renderDashboard() {
        const [title, subtitle] = pageTitle();
        setPageContent(`${heading(title, subtitle)}<div id="dashboard-content">${showLoading('Loading your dashboard…')}</div>`);
        const target = document.getElementById('dashboard-content');
        const jobs = [api.data('/dashboard/summary').then(data => ({key: 'summary', data})),
            hasRole('EMPLOYEE') ? api.data('/employees/me/assets').then(data => ({
                key: 'myAssignments',
                data
            })) : Promise.resolve(null),
            allowed({roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}) ? api.data('/allocations').then(data => ({
                key: 'allocations',
                data
            })) : Promise.resolve(null),
            allowed({roles: ['SUPER_ADMIN', 'IT_ADMIN']}) || hasPermission('MAINTENANCE_WRITE') ? api.data('/maintenance').then(data => ({
                key: 'maintenance',
                data
            })) : Promise.resolve(null),
            hasPermission('FINANCE_APPROVE') ? api.data('/purchase-requests').then(data => ({
                key: 'requests',
                data
            })) : Promise.resolve(null),
            allowed({roles: ['SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER']}) || hasPermission('REPORT_READ') ? api.data('/warranty-alerts', {withinDays: 30}).then(data => ({
                key: 'warranty',
                data
            })) : Promise.resolve(null)
        ];
        const settled = await Promise.allSettled(jobs);
        const loaded = {};
        settled.forEach(result => {
            if (result.status === 'fulfilled' && result.value) loaded[result.value.key] = result.value.data;
        });
        if (!loaded.summary && !loaded.allocations && !loaded.myAssignments) {
            target.innerHTML = errorState(settled.find(result => result.status === 'rejected')?.reason || new Error('No dashboard data is available for your role.'));
            return;
        }
        let metrics = '';
        if (loaded.summary) {
            const summary = loaded.summary;
            metrics = [
                statCard('Total assets', summary.total ?? 0, 'bi-pc-display'),
                statCard('Available', summary.available ?? 0, 'bi-check2-circle', 'green'),
                statCard('Assigned', summary.allocated ?? 0, 'bi-person-workspace'),
                statCard('Under maintenance', summary.under_maintenance ?? 0, 'bi-wrench-adjustable', 'amber')
            ].join('');
        } else {
            metrics = statCard(hasRole('EMPLOYEE') ? 'My assigned assets' : 'Active assignments', (loaded.myAssignments || (loaded.allocations || []).filter(item => item.active)).length, 'bi-laptop', 'green');
        }
        const statusHtml = loaded.summary ? `<div class="status-list">${Object.entries(loaded.summary).filter(([key]) => key !== 'total').map(([key, value]) => `<div class="status-tile"><span>${escapeHtml(titleCase(key))}</span><strong>${escapeHtml(value)}</strong></div>`).join('')}</div>` : emptyState('Your equipment', 'Open My equipment to see the items currently assigned to you.');
        const allocRows = (loaded.myAssignments || loaded.allocations || []).slice(0, 5);
        const maintRows = (loaded.maintenance || []).filter(item => item.status === 'SCHEDULED').slice(0, 5);
        const pending = (loaded.requests || []).filter(item => item.status === 'PENDING');
        const expiring = (loaded.warranty || []).slice(0, 5);
        const mini = (rows, cols, empty) => rows.length ? tableHtml(rows, cols, {actions: false}) : emptyState(empty, 'There is nothing that needs your attention right now.');
        target.innerHTML = `<div class="metrics-grid">${metrics}</div>
            <div class="grid-two">
                ${panel('Asset status overview', statusHtml, 'Live totals from your inventory.')}
                ${panel('Upcoming warranty & AMC', mini(expiring, columns.warranty.slice(1), 'No upcoming expirations'), 'Expirations within 30 days.')}
                ${(loaded.allocations || loaded.myAssignments) ? panel('Recent assignments', mini(allocRows, columns.allocations.slice(0, 4), 'No assignments recorded'), 'Latest assignment activity.') : ''}
                ${loaded.maintenance ? panel('Scheduled maintenance', mini(maintRows, columns.maintenance, 'No scheduled maintenance'), 'Open work items.') : ''}
                ${loaded.requests ? panel('Pending purchase approvals', `<div class="status-tile"><span>Requests waiting for review</span><strong>${pending.length}</strong></div><a class="btn btn-outline-primary btn-sm mt-3" href="#approvals">Open approvals</a>`, 'Finance review queue.') : ''}
            </div>`;
    }

    async function renderAssetList() {
        const toolbar = () => `<form class="toolbar" data-form-action="asset-filters">
            <input class="form-control search-control" name="q" value="${escapeHtml(state.filters.q || '')}" placeholder="Search tag or asset name">
            <select class="form-select" name="status"><option value="">All statuses</option>${['AVAILABLE', 'ALLOCATED', 'UNDER_MAINTENANCE', 'DAMAGED', 'LOST', 'RETIRED', 'DISPOSED'].map(status => `<option value="${status}" ${state.filters.status === status ? 'selected' : ''}>${escapeHtml(titleCase(status))}</option>`).join('')}</select>
            <button class="btn btn-light" type="submit"><i class="bi bi-funnel me-1"></i>Filter</button>
            ${state.filters.q || state.filters.status ? '<button class="btn btn-light" type="button" data-action="clear-asset-filters">Clear</button>' : ''}
            <span class="ms-auto loading-indicator">Searches the asset inventory</span>
        </form>`;
        await renderResource('assets', {
            endpoint: '/assets',
            columns: columns.assets,
            create: {kind: 'asset', label: 'Add asset', allowed: canWriteAssets},
            query: () => ({
                q: state.filters.q,
                status: state.filters.status,
                page: state.pageIndex,
                size: 20,
                sortBy: 'createdAt',
                direction: 'DESC'
            }),
            toolbar,
            panelSubtitle: 'Showing live inventory results. Use filters to narrow by asset name, tag or status.'
        });
    }

    async function renderEmployees() {
        await renderResource('employees', {
            endpoint: '/employees',
            columns: columns.employees,
            create: {
                kind: 'employee',
                label: 'Add employee',
                allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('EMPLOYEE_ADMIN')
            },
            query: () => ({q: state.query || undefined}),
            toolbar: () => toolSearch('Search name, employee number or email')
        });
    }

    async function renderSimplePage(page) {
        if (page === 'categories') return renderResource(page, {
            endpoint: '/asset-categories',
            columns: columns.categories,
            create: {kind: 'category', label: 'Add category', allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN')}
        });
        if (page === 'departments') return renderResource(page, {
            endpoint: '/departments',
            columns: columns.departments,
            create: {kind: 'department', label: 'Add department', allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN')}
        });
        if (page === 'vendors') return renderResource(page, {
            endpoint: '/vendors',
            columns: columns.vendors,
            create: {
                kind: 'vendor',
                label: 'Add vendor',
                allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN', 'FINANCE_ADMIN')
            }
        });
        if (['brands', 'asset-models', 'designations', 'locations'].includes(page)) {
            const endpoint = `/${catalogPathFor(page)}`;
            return renderResource(page, {
                endpoint,
                columns: columns.catalog,
                create: {kind: 'catalog', label: 'Add value', allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN')}
            });
        }
        if (page === 'employees') return renderEmployees();
        if (page === 'allocations') return renderResource(page, {
            endpoint: '/allocations',
            columns: columns.allocations,
            create: {
                kind: 'allocation',
                label: 'Assign asset',
                allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER')
            },
            emptyTitle: 'No assignments yet'
        });
        if (page === 'returns') return renderResource(page, {
            endpoint: '/returns',
            columns: columns.returns,
            actions: false,
            emptyTitle: 'No returns recorded'
        });
        if (page === 'maintenance') return renderResource(page, {
            endpoint: '/maintenance',
            columns: columns.maintenance,
            create: {
                kind: 'maintenance',
                label: 'Schedule maintenance',
                allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN') || hasPermission('MAINTENANCE_WRITE')
            }
        });
        if (page === 'licenses') return renderLicensePage();
        if (page === 'license-assignments') return renderResource(page, {
            endpoint: '/license-assignments',
            columns: columns.licenseAssignments,
            actions: row => rowActionsFor(page, row),
            emptyTitle: 'No license seats assigned'
        });
        if (page === 'purchase-orders') return renderResource(page, {
            endpoint: '/purchase-orders',
            columns: columns.purchaseOrders,
            actions: false,
            emptyTitle: 'No purchase orders yet'
        });
        if (page === 'disposals') return renderResource(page, {
            endpoint: '/disposals',
            columns: columns.disposals,
            create: {
                kind: 'disposal',
                label: 'Request disposal',
                allowed: () => hasRole('SUPER_ADMIN', 'IT_ADMIN', 'ASSET_MANAGER')
            },
            emptyTitle: 'No disposal requests'
        });
        if (page === 'warranty') return renderWarranty();
        if (page === 'depreciation') return renderDepreciation();
        if (page === 'notifications') return renderResource(page, {
            endpoint: '/notifications',
            columns: columns.notifications,
            emptyTitle: 'You’re all caught up',
            emptyText: 'There are no notifications to show.'
        });
        if (page === 'audit-logs') return renderResource(page, {
            endpoint: '/audit-logs',
            columns: columns.audit,
            actions: false,
            emptyTitle: 'No audit events recorded'
        });
        if (page === 'users') return renderUsers();
        if (page === 'procurement') return renderProcurement(false);
        if (page === 'approvals') return renderProcurement(true);
        if (page === 'reports') return renderReports();
        if (page === 'my-assets') return renderMyAssets();
        if (page === 'assets') return renderAssetList();
    }

    async function renderLicensePage() {
        const [title, subtitle] = pageTitle();
        setPageContent(`${heading(title, subtitle, `<button type="button" class="btn btn-outline-primary" data-action="new:licenseAssignment"><i class="bi bi-person-plus me-1"></i>Assign a seat</button>${topButton('new:license', 'Add license')}`)}<div id="license-content">${showLoading()}</div>`);
        try {
            const [licenses, assignments] = await Promise.all([api.data('/licenses'), api.data('/license-assignments')]);
            const licenseActions = row => rowActionsFor('licenses', row);
            const assignActions = row => rowActionsFor('license-assignments', row);
            const licenseTable = tableHtml(licenses || [], columns.licenses, {
                group: 'licenses',
                actions: licenseActions,
                emptyTitle: 'No licenses registered'
            });
            const assignmentTable = tableHtml(assignments || [], columns.licenseAssignments, {
                group: 'license-assignments',
                actions: assignActions,
                emptyTitle: 'No seats assigned yet'
            });
            document.getElementById('license-content').innerHTML = `${panel('License register', licenseTable, 'Seat totals are updated when assignments are created or released.')}${panel('Seat assignments', assignmentTable, 'Active assignments consume one seat each.')}`;
        } catch (error) {
            document.getElementById('license-content').innerHTML = errorState(error);
        }
    }

    async function renderWarranty() {
        const [title, subtitle] = pageTitle();
        const days = state.filters.withinDays ?? 30;
        setPageContent(`${heading(title, subtitle)}<div id="warranty-content">${showLoading()}</div>`);
        try {
            const rows = await api.data('/warranty-alerts', {withinDays: days});
            const controls = `<form class="toolbar" data-form-action="warranty-filter"><label class="form-label mb-0" for="within-days">Expires within</label><select class="form-select" name="withinDays" id="within-days">${[[7, '7 days'], [30, '30 days'], [60, '60 days'], [90, '90 days'], [365, '1 year']].map(([value, label]) => `<option value="${value}" ${Number(days) === value ? 'selected' : ''}>${label}</option>`).join('')}</select><button class="btn btn-light">Apply</button></form>`;
            document.getElementById('warranty-content').innerHTML = `${controls}${panel('Upcoming expirations', tableHtml(rows || [], columns.warranty, {
                actions: false,
                emptyTitle: 'No coverage expiring in this period',
                emptyText: 'Try a longer time window to review later expirations.'
            }), 'Warranty, AMC and software-license dates returned by the backend.')}`;
        } catch (error) {
            document.getElementById('warranty-content').innerHTML = errorState(error);
        }
    }

    async function renderDepreciation() {
        const [title, subtitle] = pageTitle();
        const asOf = state.filters.asOf || '';
        setPageContent(`${heading(title, subtitle, `<a class="btn btn-outline-primary" href="/export/depreciation.pdf"><i class="bi bi-file-earmark-pdf me-1"></i>Download PDF</a>`)}<div id="depreciation-content">${showLoading()}</div>`);
        try {
            const rows = await api.data('/depreciation', {asOf});
            const controls = `<form class="toolbar" data-form-action="depreciation-filter"><label class="form-label mb-0" for="as-of">Value as of</label><input class="form-control" type="date" id="as-of" name="asOf" value="${escapeHtml(asOf)}"><button class="btn btn-light">Apply</button><span class="loading-indicator">Values follow the configured straight-line method.</span></form>`;
            document.getElementById('depreciation-content').innerHTML = `${controls}${panel('Asset book values', tableHtml(rows || [], columns.depreciation, {
                actions: row => rowActionsFor('depreciation', row),
                emptyTitle: 'No assets available for valuation'
            }), 'Book value is calculated using current asset settings.')}`;
        } catch (error) {
            document.getElementById('depreciation-content').innerHTML = errorState(error);
        }
    }

    async function renderUsers() {
        const [title, subtitle] = pageTitle();
        const buttons = `${topButton('new:user', 'Create user')}${topButton('new:role', 'Create role', 'bi-shield-plus', 'outline-primary')}`;
        setPageContent(`${heading(title, subtitle, buttons)}<div id="user-content">${showLoading()}</div>`);
        try {
            const [users, roles] = await Promise.all([api.data('/users'), api.data('/roles')]);
            const usersTable = tableHtml(users || [], columns.users, {
                group: 'users',
                actions: row => rowActionsFor('users', row),
                emptyTitle: 'No user accounts'
            });
            const rolesTable = tableHtml(roles || [], columns.roles, {
                group: 'roles',
                actions: row => rowActionsFor('roles', row),
                emptyTitle: 'No roles configured'
            });
            document.getElementById('user-content').innerHTML = `${panel('User accounts', usersTable, 'Deactivate accounts to revoke their access without deleting history.')}${panel('Roles & permissions', rolesTable, 'System roles are protected from deletion.')}`;
        } catch (error) {
            document.getElementById('user-content').innerHTML = errorState(error);
        }
    }

    async function renderProcurement(approvalsOnly) {
        const page = approvalsOnly ? 'approvals' : 'procurement';
        const [title, subtitle] = pageTitle(page);
        const buttons = approvalsOnly ? '' : topButton('new:purchaseRequest', 'New request');
        setPageContent(`${heading(title, subtitle, buttons)}<div id="procurement-content">${showLoading()}</div>`);
        try {
            const managing = hasRole('SUPER_ADMIN', 'IT_ADMIN', 'FINANCE_ADMIN') || hasPermission('FINANCE_APPROVE');
            const endpoint = managing ? '/purchase-requests' : '/purchase-requests/mine';
            let rows = await api.data(endpoint);
            rows = rows || [];
            if (approvalsOnly) rows = rows.filter(row => row.status === 'PENDING');
            const current = approvalsOnly ? 'approvals' : 'procurement';
            const grid = rows.length ? tableHtml(rows, columns.requests, {
                group: current,
                actions: row => rowActionsFor(current, row),
                emptyTitle: approvalsOnly ? 'No pending approvals' : 'No requests found'
            }) : emptyState(approvalsOnly ? 'No pending approvals' : 'No purchase requests', approvalsOnly ? 'There are no purchase requests waiting for review.' : 'Submit a request to start the approval process.');
            document.getElementById('procurement-content').innerHTML = panel(approvalsOnly ? 'Purchase approvals' : (managing ? 'Purchase requests' : 'My requests'), grid, approvalsOnly ? 'Approvals and rejections use the finance review API.' : 'Approved requests become purchase orders and can be received into inventory.');
            state.page = page;
        } catch (error) {
            document.getElementById('procurement-content').innerHTML = errorState(error);
        }
    }

    async function renderMyAssets() {
        const [title, subtitle] = pageTitle();
        setPageContent(`${heading(title, subtitle)}<div id="my-assets-content">${showLoading()}</div>`);
        try {
            const [employee, assets] = await Promise.all([api.data('/employees/me'), api.data('/employees/me/assets')]);
            const rows = assets || [];
            const detail = `<div class="status-list"><div class="status-tile"><span>Employee</span><strong>${escapeHtml(employee.fullName)}</strong></div><div class="status-tile"><span>Employee number</span><strong>${escapeHtml(employee.employeeNumber)}</strong></div><div class="status-tile"><span>Department ID</span><strong>${escapeHtml(employee.departmentId ?? '—')}</strong></div><div class="status-tile"><span>Designation</span><strong>${escapeHtml(employee.designation ?? '—')}</strong></div></div>`;
            document.getElementById('my-assets-content').innerHTML = `${panel('My employee profile', detail)}${panel('Assigned equipment', tableHtml(rows, columns.allocations.slice(0, 4), {
                actions: false,
                emptyTitle: 'No equipment assigned to you'
            }))}`;
        } catch (error) {
            document.getElementById('my-assets-content').innerHTML = errorState(error);
        }
    }

    async function renderReports() {
        const [title, subtitle] = pageTitle();
        setPageContent(`${heading(title, subtitle)}<div id="reports-content">${showLoading()}</div>`);
        try {
            const summary = await api.data('/dashboard/summary');
            const cards = [statCard('Total assets', summary.total ?? 0, 'bi-pc-display'), statCard('Available', summary.available ?? 0, 'bi-check2-circle', 'green'), statCard('Assigned', summary.allocated ?? 0, 'bi-person-workspace'), statCard('Under maintenance', summary.under_maintenance ?? 0, 'bi-wrench-adjustable', 'amber')].join('');
            const reports = `<div class="report-links"><a class="report-link" href="/export/assets.csv"><i class="bi bi-filetype-csv"></i><span><strong>Asset inventory CSV</strong><small>Download current asset list</small></span></a><a class="report-link" href="/export/assets.pdf"><i class="bi bi-file-earmark-pdf"></i><span><strong>Asset inventory PDF</strong><small>Download a printable inventory</small></span></a>${hasPermission('DEPRECIATION_ADMIN') ? '<a class="report-link" href="/export/depreciation.pdf"><i class="bi bi-graph-down-arrow"></i><span><strong>Depreciation PDF</strong><small>Download book-value report</small></span></a>' : ''}</div>`;
            document.getElementById('reports-content').innerHTML = `<div class="metrics-grid">${cards}</div>${panel('Available exports', reports, 'Exports are generated by the backend from current records.')}`;
        } catch (error) {
            document.getElementById('reports-content').innerHTML = errorState(error);
        }
    }

    const accessRules = Object.fromEntries(navGroups.flatMap(group => group.items.map(([id, , , rule]) => [id, rule])));

    function routeAllowed(page) {
        if (page === 'dashboard') return true;
        const rule = accessRules[page];
        return allowed(rule);
    }

    function schemaFor(kind) {
        if (kind === 'role') return roleFormSchema();
        if (kind === 'user') return userCreateSchema();
        if (kind === 'userEdit') return userUpdateSchema();
        if (kind === 'userReset') return userPasswordSchema();
        if (kind === 'status') return statusSchema();
        if (kind === 'depreciation') return depreciationSchema();
        if (kind === 'rolePermissions') return {
            title: 'Role permissions',
            fields: [{
                name: 'permissions',
                label: 'Permissions',
                type: 'async-multiple',
                full: true,
                load: async () => (await api.data('/permissions') || []).map(item => ({
                    value: item,
                    label: titleCase(item)
                }))
            }],
            build: v => ({permissions: v.permissions || []})
        };
        if (kind === 'catalog') return {...formSchemas.catalog, endpoint: `/${catalogPathFor(state.page)}`};
        return formSchemas[kind];
    }

    function endpointForForm(kind, id, schema) {
        const idPart = id === null || id === undefined ? '' : `/${safePath(id)}`;
        if (kind === 'department') return `/departments${idPart}`;
        if (kind === 'employee') return `/employees${idPart}`;
        if (kind === 'category') return `/asset-categories${idPart}`;
        if (kind === 'vendor') return `/vendors${idPart}`;
        if (kind === 'asset') return `/assets${idPart}`;
        if (kind === 'license') return `/licenses${idPart}`;
        if (kind === 'catalog') return `/${catalogPathFor(state.page)}${idPart}`;
        if (kind === 'role') return `/roles${idPart}`;
        if (kind === 'user') return '/users';
        if (kind === 'userEdit') return `/users/${safePath(id)}`;
        if (kind === 'userReset') return `/users/${safePath(id)}/reset-password`;
        if (kind === 'allocation') return '/allocations';
        if (kind === 'return') return '/returns';
        if (kind === 'maintenance') return '/maintenance';
        if (kind === 'licenseAssignment') return '/licenses/assignments';
        if (kind === 'purchaseRequest') return '/purchase-requests';
        if (kind === 'receive') return `/purchase-requests/${safePath(id)}/receive`;
        if (kind === 'disposal') return '/disposals';
        if (kind === 'status') return `/assets/${safePath(id)}/status`;
        if (kind === 'depreciation') return `/assets/${safePath(id)}/depreciation`;
        if (kind === 'rolePermissions') return `/roles/${safePath(id)}/permissions`;
        return schema.endpoint || '';
    }

    function methodForForm(kind, id) {
        if (kind === 'userReset' || kind === 'receive' || kind === 'rolePermissions' || kind === 'allocation' || kind === 'return' || kind === 'maintenance' || kind === 'licenseAssignment' || kind === 'purchaseRequest' || kind === 'disposal') return 'POST';
        if (kind === 'status') return 'PATCH';
        return id === null || id === undefined ? 'POST' : 'PUT';
    }

    async function renderField(field, record = {}) {
        const value = record[field.name] ?? '';
        if (field.type === 'hidden') return `<input type="hidden" name="${field.name}" value="${escapeHtml(value)}">`;
        const attributes = `${field.required ? 'required' : ''} ${field.min !== undefined ? `min="${escapeHtml(field.min)}"` : ''} ${field.max !== undefined ? `maxlength="${escapeHtml(field.max)}"` : ''} ${field.step ? `step="${escapeHtml(field.step)}"` : ''} ${field.pattern ? `pattern="${escapeHtml(field.pattern)}"` : ''}`;
        const full = field.full ? 'field-full' : '';
        let control = '';
        if (field.type === 'textarea') {
            control = `<textarea class="form-control" name="${field.name}" rows="3" ${attributes}>${escapeHtml(value)}</textarea>`;
        } else if (field.type === 'select' || field.type === 'async-select' || field.type === 'async-multiple' || field.type === 'catalog-select') {
            let choices = [];
            if (Array.isArray(field.options)) choices = field.options.map(item => Array.isArray(item) ? ({
                value: item[0],
                label: item[1]
            }) : item);
            if (typeof field.options === 'string') {
                const result = await api.data(field.options);
                choices = (result || []).map(item => ({
                    value: item[field.value || 'id'],
                    label: item[field.text || 'name']
                }));
            }
            if (field.type === 'catalog-select') choices = await catalogOptions(field.catalog);
            if (field.load) choices = await field.load();
            const multiple = field.type === 'async-multiple';
            const selected = multiple ? (Array.isArray(value) ? value.map(String) : []) : [String(value)];
            if (!multiple && value !== '' && !choices.some(item => String(item.value) === String(value))) choices.unshift({
                value,
                label: value
            });
            const optionHtml = choices.map(item => `<option value="${escapeHtml(item.value)}" ${selected.includes(String(item.value)) ? 'selected' : ''}>${escapeHtml(item.label ?? item.text ?? item.value)}</option>`).join('');
            control = `<select class="form-select" name="${field.name}" ${multiple ? 'multiple size="6"' : ''} ${field.required ? 'required' : ''}>${multiple ? '' : `<option value="">${escapeHtml(field.blank || 'Select an option')}</option>`}${optionHtml}</select>`;
        } else {
            const type = field.type || 'text';
            control = `<input class="form-control" type="${type}" name="${field.name}" value="${escapeHtml(value)}" ${attributes} ${type === 'number' ? 'inputmode="decimal"' : ''}>`;
        }
        return `<div class="${full}"><label class="form-label" for="field-${field.name}">${escapeHtml(field.label)}${field.required ? ' <span class="text-danger">*</span>' : ''}</label>${control}${field.help ? `<div class="form-text">${escapeHtml(field.help)}</div>` : ''}</div>`;
    }

    async function openForm(kind, record = null, id = null) {
        const schema = schemaFor(kind);
        if (!schema) return toast('This action is not available.', 'error');
        if (kind === 'depreciation' && id) record = await api.data(`/assets/${safePath(id)}`);
        const fieldHtml = [];
        for (const field of schema.fields) fieldHtml.push(await renderField(field, record || {}));
        state.form = {
            kind,
            schema,
            record,
            id,
            endpoint: endpointForForm(kind, id, schema),
            method: methodForForm(kind, id)
        };
        document.getElementById('dialog-title').textContent = `${id !== null && id !== undefined && !['return', 'receive', 'status', 'depreciation', 'userReset', 'rolePermissions'].includes(kind) ? 'Edit' : ''} ${schema.title}`.trim();
        document.getElementById('dialog-fields').innerHTML = `<div class="field-grid">${fieldHtml.join('')}</div>`;
        document.getElementById('dialog-error').hidden = true;
        document.getElementById('dialog-submit').textContent = kind === 'userReset' ? 'Reset password' : kind === 'receive' ? 'Receive assets' : 'Save changes';
        dialog.showModal();
    }

    function fieldValues(schema) {
        const values = {};
        schema.fields.forEach(field => {
            const control = dialogForm.elements.namedItem(field.name);
            if (field.type === 'async-multiple') values[field.name] = Array.from(control?.selectedOptions || []).map(option => option.value);
            else values[field.name] = control?.value ?? '';
        });
        return values;
    }

    async function submitForm(event) {
        event.preventDefault();
        if (!state.form || !dialogForm.reportValidity()) return;
        const button = document.getElementById('dialog-submit');
        const errorBox = document.getElementById('dialog-error');
        errorBox.hidden = true;
        button.disabled = true;
        button.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Saving…';
        try {
            const form = state.form;
            const payload = form.schema.build(fieldValues(form.schema));
            let response;
            if (form.method === 'POST') response = await api.post(form.endpoint, payload);
            else if (form.method === 'PUT') response = await api.put(form.endpoint, payload);
            else if (form.method === 'PATCH') response = await api.patch(form.endpoint, payload);
            const successMessage = response?.message || `${form.schema.title} saved successfully.`;
            dialog.close();
            toast(successMessage);
            await renderCurrent();
            if (form.kind === 'notifications') await loadUnreadCount();
        } catch (error) {
            errorBox.textContent = error.message;
            errorBox.hidden = false;
        } finally {
            button.disabled = false;
            button.textContent = state.form?.kind === 'userReset' ? 'Reset password' : state.form?.kind === 'receive' ? 'Receive assets' : 'Save changes';
        }
    }

    function openUserMenu() {
        const menu = document.getElementById('user-menu');
        menu?.classList.toggle('open');
        const button = menu?.querySelector('[data-action="user-menu"]');
        button?.setAttribute('aria-expanded', menu.classList.contains('open') ? 'true' : 'false');
    }

    function closeDialog() {
        if (dialog.open) dialog.close();
        state.form = null;
    }

    async function renderCurrent() {
        if (!pages[state.page]) state.page = 'dashboard';
        document.getElementById('topbar-page').textContent = pageTitle()[0];
        root.querySelectorAll('.side-link').forEach(link => link.classList.toggle('active', link.dataset.page === state.page));
        closeMobileMenu();
        const main = document.getElementById('page-root');
        if (!routeAllowed(state.page)) {
            setPageContent(`<div class="access-denied"><i class="bi bi-shield-lock fs-2 text-primary"></i><h2 class="h5 mt-3">You don’t have access to this section</h2><p class="text-secondary">Your account role does not allow this page. Contact an administrator if you need access.</p><a class="btn btn-primary" href="#dashboard">Back to dashboard</a></div>`);
            return;
        }
        if (state.page === 'dashboard') return renderDashboard();
        if (state.page === 'assets') return renderAssetList();
        if (state.page === 'procurement') return renderProcurement(false);
        if (state.page === 'approvals') return renderProcurement(true);
        if (state.page === 'reports') return renderReports();
        if (state.page === 'my-assets') return renderMyAssets();
        if (state.page === 'warranty') return renderWarranty();
        if (state.page === 'depreciation') return renderDepreciation();
        return renderSimplePage(state.page);
    }

    async function loadUnreadCount() {
        if (!hasRole('SUPER_ADMIN', 'IT_ADMIN', 'IT_SUPPORT', 'FINANCE_ADMIN')) return;
        try {
            const notes = await api.data('/notifications');
            state.unread = (notes || []).filter(note => !note.readFlag).length;
            const badge = root.querySelector('.side-link[data-page="notifications"] .badge');
            if (badge) badge.textContent = state.unread;
            const navLink = root.querySelector('.topbar .notification-link');
            if (navLink && state.unread && !navLink.querySelector('.notification-dot')) navLink.insertAdjacentHTML('beforeend', '<span class="notification-dot"></span>');
            if (navLink && !state.unread) navLink.querySelector('.notification-dot')?.remove();
        } catch { /* this role may not be allowed to view notification records */
        }
    }

    function navTo(page) {
        state.page = page;
        if (location.hash !== `#${page}`) location.hash = `#${page}`;
        renderCurrent();
    }

    function onHashChange() {
        const next = decodeURIComponent(location.hash.replace(/^#/, '').split('?')[0]);
        state.page = next && pages[next] ? next : 'dashboard';
        state.pageIndex = 0;
        renderCurrent();
    }

    dialogForm.addEventListener('submit', submitForm);
    dialog.addEventListener('click', event => {
        if (event.target.closest('[data-close-dialog]')) closeDialog();
    });
    dialog.addEventListener('cancel', () => {
        state.form = null;
    });
    root.addEventListener('submit', async event => {
        const form = event.target.closest('form[data-form-action]');
        if (!form) return;
        event.preventDefault();
        const values = new FormData(form);
        if (form.dataset.formAction === 'search') state.query = String(values.get('q') || '').trim();
        if (form.dataset.formAction === 'asset-filters') {
            state.filters.q = String(values.get('q') || '').trim();
            state.filters.status = String(values.get('status') || '');
            state.pageIndex = 0;
        }
        if (form.dataset.formAction === 'warranty-filter') state.filters.withinDays = String(values.get('withinDays') || '30');
        if (form.dataset.formAction === 'depreciation-filter') state.filters.asOf = String(values.get('asOf') || '');
        await renderCurrent();
    });
    root.addEventListener('click', async event => {
        const target = event.target.closest('[data-action]');
        if (!target) return;
        const action = target.dataset.action;
        const id = target.dataset.id;
        const group = target.closest('tr')?.dataset.group || state.page;
        const row = id === undefined ? null : rowById(id, group);
        try {
            if (action === 'menu') {
                document.getElementById('sidebar').classList.add('open');
                document.getElementById('mobile-backdrop').classList.add('show');
                return;
            }
            if (action === 'user-menu') {
                openUserMenu();
                return;
            }
            if (action === 'logout') {
                target.disabled = true;
                await api.post('/auth/logout', {});
                location.href = '/login';
                return;
            }
            if (action === 'change-password') {
                state.form = {
                    kind: 'changePassword',
                    schema: {
                        title: 'Change password',
                        fields: [{
                            name: 'currentPassword',
                            label: 'Current password',
                            type: 'password',
                            required: true
                        }, {
                            name: 'newPassword',
                            label: 'New password',
                            type: 'password',
                            required: true,
                            min: 12,
                            max: 100
                        }],
                        build: v => v
                    },
                    endpoint: '/auth/change-password',
                    method: 'PUT'
                };
                document.getElementById('dialog-title').textContent = 'Change password';
                document.getElementById('dialog-fields').innerHTML = '<div class="field-grid"><div><label class="form-label">Current password</label><input class="form-control" name="currentPassword" type="password" required></div><div><label class="form-label">New password (12 or more characters)</label><input class="form-control" name="newPassword" type="password" minlength="12" maxlength="100" required></div></div>';
                document.getElementById('dialog-submit').textContent = 'Update password';
                dialog.showModal();
                return;
            }
            if (action === 'new:asset') return openForm('asset');
            if (action === 'new:department') return openForm('department');
            if (action === 'new:employee') return openForm('employee');
            if (action === 'new:category') return openForm('category');
            if (action === 'new:catalog') return openForm('catalog');
            if (action === 'new:vendor') return openForm('vendor');
            if (action === 'new:license') return openForm('license');
            if (action === 'new:licenseAssignment') return openForm('licenseAssignment');
            if (action === 'new:allocation') return openForm('allocation');
            if (action === 'new:maintenance') return openForm('maintenance');
            if (action === 'new:purchaseRequest') return openForm('purchaseRequest');
            if (action === 'new:disposal') return openForm('disposal');
            if (action === 'new:user') return openForm('user');
            if (action === 'new:role') return openForm('role');
            if (action === 'clear-search') {
                state.query = '';
                return renderCurrent();
            }
            if (action === 'clear-asset-filters') {
                state.filters.q = '';
                state.filters.status = '';
                state.pageIndex = 0;
                return renderCurrent();
            }
            if (action === 'page-prev') {
                state.pageIndex = Math.max(0, state.pageIndex - 1);
                return renderCurrent();
            }
            if (action === 'page-next') {
                state.pageIndex += 1;
                return renderCurrent();
            }
            if (action === 'retry') return renderCurrent();
            if (action === 'asset-details') return openAssetDetails(id);
            if (action === 'asset-history') return openAssetHistory(id);
            if (action === 'edit-asset') return openForm('asset', row, id);
            if (action === 'asset-status') return openForm('status', row ? {status: row.status} : null, id);
            if (action === 'asset-depreciation') return openForm('depreciation', null, id);
            if (action === 'edit-department') return openForm('department', row, id);
            if (action === 'edit-category') return openForm('category', row, id);
            if (action === 'edit-catalog') return openForm('catalog', row, id);
            if (action === 'edit-employee') return openForm('employee', row, id);
            if (action === 'edit-vendor') return openForm('vendor', row, id);
            if (action === 'toggle-department') return toggleStatus(`/departments/${safePath(id)}/status`, row, 'department');
            if (action === 'toggle-category') return toggleStatus(`/asset-categories/${safePath(id)}/status`, row, 'category');
            if (action === 'toggle-employee') return toggleStatus(`/employees/${safePath(id)}/status`, row, 'employee');
            if (action === 'toggle-vendor') return toggleStatus(`/vendors/${safePath(id)}/status`, row, 'vendor');
            if (action === 'delete-catalog') return removeCatalog(id, row);
            if (action === 'employee-assets') return openEmployeeAssignments(id, false);
            if (action === 'employee-history') return openEmployeeAssignments(id, true);
            if (action === 'allocation-return') return openForm('return', {allocationId: id});
            if (action === 'maintenance-complete') return confirmAction('Mark this maintenance work complete?', () => api.post(`/maintenance/${safePath(id)}/complete`));
            if (action === 'maintenance-cancel') return confirmAction('Cancel this scheduled maintenance work?', () => api.post(`/maintenance/${safePath(id)}/cancel`));
            if (action === 'edit-license') return openForm('license', row, id);
            if (action === 'release-license') return confirmAction('Release this license seat?', () => api.post(`/licenses/assignments/${safePath(id)}/release`));
            if (action === 'approve-purchase' || action === 'reject-purchase') return confirmAction(action === 'approve-purchase' ? 'Approve this purchase request?' : 'Reject this purchase request?', () => api.post(`/purchase-requests/${safePath(id)}/decision`, {approve: action === 'approve-purchase'}));
            if (action === 'receive-purchase') return openForm('receive', row, id);
            if (action === 'approve-disposal' || action === 'reject-disposal') return confirmAction(action === 'approve-disposal' ? 'Approve this asset disposal?' : 'Reject this asset disposal?', () => api.post(`/disposals/${safePath(id)}/decision`, {approve: action === 'approve-disposal'}));
            if (action === 'mark-read') {
                await api.post(`/notifications/${safePath(id)}/read`);
                toast('Notification marked as read.');
                await loadUnreadCount();
                return renderCurrent();
            }
            if (action === 'edit-user') return openForm('userEdit', row, id);
            if (action === 'reset-user-password') return openForm('userReset', null, id);
            if (action === 'toggle-user') return toggleStatus(`/users/${safePath(id)}/status`, row, 'user');
            if (action === 'edit-role') return openForm('role', row, id);
            if (action === 'role-permissions') return openForm('rolePermissions', row, id);
            if (action === 'delete-role') return confirmAction(`Delete role ${id}?`, () => api.delete(`/roles/${safePath(id)}`));
        } catch (error) {
            toast(error.message, 'error');
        }
    });
    document.addEventListener('click', event => {
        if (!event.target.closest('#user-menu')) document.getElementById('user-menu')?.classList.remove('open');
    });
    window.addEventListener('hashchange', onHashChange);
    window.addEventListener('assetsphere:session-expired', () => {
        location.href = '/login?expired';
    });

    async function toggleStatus(endpoint, row, label) {
        const active = !row?.active;
        const message = active ? `Activate this ${label}?` : `Deactivate this ${label}?`;
        await confirmAction(message, () => api.patch(endpoint, {active}));
    }

    async function removeCatalog(id, row) {
        if (!window.confirm(`Deactivate ${row?.name || 'this catalog value'}?`)) return;
        const endpoint = `/${catalogPathFor(state.page)}/${safePath(id)}`;
        const response = await api.delete(endpoint);
        toast(response?.message || 'Catalog value deactivated.');
        await renderCurrent();
    }

    async function confirmAction(message, operation) {
        if (!window.confirm(message)) return;
        const response = await operation();
        toast(response?.message || 'Change saved successfully.');
        await renderCurrent();
        await loadUnreadCount();
    }

    function showInfoDialog(title, contents) {
        state.form = null;
        document.getElementById('dialog-title').textContent = title;
        document.getElementById('dialog-fields').innerHTML = contents;
        document.getElementById('dialog-error').hidden = true;
        document.getElementById('dialog-submit').hidden = true;
        dialog.showModal();
        dialog.addEventListener('close', () => {
            document.getElementById('dialog-submit').hidden = false;
        }, {once: true});
    }

    async function openAssetDetails(id) {
        const asset = await api.data(`/assets/${safePath(id)}`);
        const history = await api.data(`/assets/${safePath(id)}/history`).catch(() => []);
        const rows = [
            ['Asset tag', asset.assetTag], ['Name', asset.name], ['Category', asset.category], ['Brand / model', [asset.brand, asset.model].filter(Boolean).join(' / ')],
            ['Serial number', asset.serialNumber], ['Status', titleCase(asset.status)], ['Vendor', asset.vendor], ['Location', asset.location],
            ['Purchased', shortDate(asset.purchaseDate)], ['Purchase price', money(asset.purchasePrice)], ['Warranty ends', shortDate(asset.warrantyEnd)],
            ['AMC provider', asset.amcProvider], ['AMC contract', asset.amcContract], ['AMC ends', shortDate(asset.amcEnd)],
            ['Useful life', `${asset.usefulLifeYears} years`], ['Residual value', money(asset.residualValue)]
        ];
        const details = `<div class="field-grid">${rows.map(([label, value]) => `<div><div class="eyebrow">${escapeHtml(label)}</div><div class="mt-1 fw-semibold">${escapeHtml(value || '—')}</div></div>`).join('')}</div>`;
        const historyColumns = [
            {label: 'Action', render: item => statusBadge(item.action)}, {label: 'Details', key: 'details'},
            {label: 'Actor', key: 'actor'}, {label: 'When', render: item => shortDate(item.occurredAt)}
        ];
        showInfoDialog(`${asset.assetTag} · ${asset.name}`, `${panel('Asset details', details)}${panel('Lifecycle history', tableHtml(history || [], historyColumns, {
            actions: false,
            group: 'asset-history',
            emptyTitle: 'No history recorded'
        }))}`);
    }

    async function openAssetHistory(id) {
        const asset = await api.data(`/assets/${safePath(id)}`);
        const history = await api.data(`/assets/${safePath(id)}/history`);
        const historyColumns = [
            {label: 'Action', render: item => statusBadge(item.action)}, {label: 'Details', key: 'details'},
            {label: 'Actor', key: 'actor'}, {label: 'When', render: item => shortDate(item.occurredAt)}
        ];
        showInfoDialog(`History · ${asset.assetTag}`, tableHtml(history || [], historyColumns, {
            actions: false,
            group: 'asset-history',
            emptyTitle: 'No history recorded'
        }));
    }

    async function openEmployeeAssignments(id, historyOnly) {
        const employee = await api.data(`/employees/${safePath(id)}`);
        const path = historyOnly ? `/employees/${safePath(id)}/history` : `/employees/${safePath(id)}/assets`;
        const records = await api.data(path);
        const action = historyOnly ? 'Assignment history' : 'Currently assigned equipment';
        showInfoDialog(`${action} · ${employee.fullName}`, tableHtml(records || [], columns.allocations, {
            actions: false,
            group: `employee-${historyOnly ? 'history' : 'assets'}`,
            emptyTitle: historyOnly ? 'No assignment history' : 'No assigned assets'
        }));
    }

    async function initialize() {
        try {
            const user = await api.get('/auth/me');
            state.user = user;
            state.roles = Array.isArray(user.roles) ? user.roles : [];
            state.permissions = Array.isArray(user.permissions) ? user.permissions : [];
            const hashPage = decodeURIComponent(location.hash.replace(/^#/, '').split('?')[0]);
            state.page = pages[hashPage] ? hashPage : 'dashboard';
            shell();
            await loadUnreadCount();
            await renderCurrent();
            state.refreshTimer = window.setInterval(loadUnreadCount, 60000);
        } catch (error) {
            if (!location.pathname.endsWith('/login')) location.href = `/login${error.message.includes('session') ? '?expired' : ''}`;
        }
    }

    initialize();
})();
