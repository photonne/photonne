<script lang="ts">
	import { createQuery, useQueryClient } from '@tanstack/svelte-query';
	import {
		deleteUser,
		promoteToPrimaryAdmin,
		resetUserTotp,
		updateUser,
		type UserDto
	} from '#lib/api/index.js';
	import {
		getAdminStatsOptions,
		getAdminStatsQueryKey,
		getAllUsersOptions,
		getAllUsersQueryKey,
		getCurrentUserOptions,
		getCurrentUserQueryKey
	} from '#lib/api/generated/@tanstack/svelte-query.gen.js';
	import AdminPage from '#lib/admin/AdminPage.svelte';
	import ConfirmDialog from '#lib/components/ConfirmDialog.svelte';
	import { useDemoMode } from '#lib/admin/demo.svelte.js';
	import { errorText } from '#lib/admin/errors.js';
	import { count, localDate, localDateTime, relativeTime } from '#lib/admin/format.js';
	import { adminIcons } from '#lib/admin/icons.js';
	import ResetPasswordDialog from '#lib/admin/ResetPasswordDialog.svelte';
	import UserDialog from '#lib/admin/UserDialog.svelte';
	import {
		canChangeRoleOrStatus,
		canDelete,
		canPromote,
		displayName,
		initials,
		matchesQuery,
		nextSort,
		quotaLevel,
		quotaShare,
		sortUsers,
		type AdminUser,
		type SortDirection,
		type UserSortKey
	} from '#lib/admin/users.js';
	import { session } from '#lib/auth/session.svelte.js';
	import PopupMenu, { type MenuEntry } from '#lib/components/ui/PopupMenu.svelte';
	import Icon from '#lib/components/Icon.svelte';
	import Skeleton from '#lib/components/ui/Skeleton.svelte';
	import { toasts } from '#lib/components/toasts.svelte.js';
	import { formatBytes } from '#lib/format.js';
	import { tonneos, tonneosHref } from '#lib/tonneos.svelte.js';
	import { m } from '#lib/paraglide/messages.js';

	type Filter = 'all' | 'admins' | 'users' | 'inactive';

	const queryClient = useQueryClient();
	const usersQuery = createQuery(() => getAllUsersOptions());
	// Storage per user comes from the stats; the table works without it.
	const statsQuery = createQuery(() => getAdminStatsOptions());
	// A fresh "me": whether I'm the primary admin can change while signed in.
	const meQuery = createQuery(() => getCurrentUserOptions());
	const me = $derived(meQuery.data ?? session.user);
	// The public demo lets visitors manage regular accounts only; admins stay as they are.
	const demo = useDemoMode();
	const locked = (user: UserDto) => demo.readOnly && user.role === 'Admin';

	let search = $state('');
	let filter = $state<Filter>('all');
	let sort = $state<{ key: UserSortKey; direction: SortDirection }>({
		key: 'name',
		direction: 'asc'
	});

	let editing = $state<{ user: UserDto | null } | null>(null);
	let resetting = $state<UserDto | null>(null);
	let confirming = $state<{ kind: 'delete' | 'promote' | 'totp'; user: AdminUser } | null>(null);
	let busy = $state(false);

	const users = $derived.by((): AdminUser[] => {
		const usage = new Map(
			// The quota only counts the personal space: shared folders and
			// external libraries are measured apart.
			(statsQuery.data?.users ?? []).map((u) => [u.userId, u.personalBytes])
		);
		return (usersQuery.data ?? []).map((u) => ({
			...u,
			id: u.id ?? '',
			username: u.username ?? '',
			usedBytes: usage.get(u.id ?? '') ?? (statsQuery.data ? 0 : null)
		}));
	});

	const totals = $derived({
		all: users.length,
		admins: users.filter((u) => u.role === 'Admin').length,
		inactive: users.filter((u) => !u.isActive).length
	});

	const filters = $derived<{ value: Filter; label: string; total: number }[]>([
		{ value: 'all', label: m.admin_users_filter_all(), total: totals.all },
		{ value: 'admins', label: m.admin_users_filter_admins(), total: totals.admins },
		{ value: 'users', label: m.admin_users_filter_users(), total: totals.all - totals.admins },
		{ value: 'inactive', label: m.admin_users_filter_inactive(), total: totals.inactive }
	]);

	const rows = $derived(
		sortUsers(
			users.filter(
				(u) =>
					matchesQuery(u, search) &&
					(filter === 'all' ||
						(filter === 'admins' && u.role === 'Admin') ||
						(filter === 'users' && u.role !== 'Admin') ||
						(filter === 'inactive' && !u.isActive))
			),
			sort.key,
			sort.direction
		)
	);

	const columns: { key: UserSortKey; label: () => string; class?: string }[] = [
		{ key: 'name', label: m.admin_users_col_user },
		{ key: 'role', label: m.admin_users_col_role, class: 'role-col' },
		{ key: 'status', label: m.admin_users_col_status, class: 'status-col' },
		{ key: 'usage', label: m.admin_users_col_storage },
		{ key: 'lastLogin', label: m.admin_users_col_last_login, class: 'wide' },
		{ key: 'created', label: m.admin_users_col_created, class: 'wider' }
	];

	function refresh() {
		return Promise.all([
			queryClient.invalidateQueries({ queryKey: getAllUsersQueryKey() }),
			queryClient.invalidateQueries({ queryKey: getCurrentUserQueryKey() })
		]);
	}

	let refreshing = $state(false);
	async function refreshPage() {
		refreshing = true;
		await Promise.all([
			refresh(),
			queryClient.invalidateQueries({ queryKey: getAdminStatsQueryKey() })
		]);
		refreshing = false;
	}

	function saved(user: UserDto, created: boolean) {
		editing = null;
		toasts.show(
			created
				? m.admin_users_created({ name: user.username ?? '' })
				: m.admin_users_updated({ name: user.username ?? '' })
		);
		refresh();
	}

	async function setActive(user: AdminUser, isActive: boolean, offerUndo = true) {
		const { error } = await updateUser({ path: { id: user.id }, body: { isActive } });
		if (error) {
			toasts.error(errorText(error));
			return;
		}
		refresh();
		toasts.show(
			isActive
				? m.admin_users_activated({ name: user.username })
				: m.admin_users_deactivated({ name: user.username }),
			offerUndo
				? { action: { label: m.action_undo(), run: () => setActive(user, !isActive, false) } }
				: {}
		);
	}

	async function confirm() {
		if (!confirming) return;
		const { kind, user } = confirming;
		busy = true;
		const { error } =
			kind === 'delete'
				? await deleteUser({ path: { id: user.id } })
				: kind === 'totp'
					? await resetUserTotp({ path: { id: user.id } })
					: await promoteToPrimaryAdmin({ path: { id: user.id } });
		busy = false;
		confirming = null;
		if (error) {
			toasts.error(errorText(error));
			return;
		}
		toasts.show(
			kind === 'delete'
				? m.admin_users_deleted({ name: user.username })
				: kind === 'totp'
					? m.admin_users_totp_done({ name: user.username })
					: m.admin_users_promoted({ name: user.username })
		);
		refresh();
	}

	/** The row's secondary actions, in the "⋮" menu: only what applies to this user. */
	function menuItems(user: AdminUser): MenuEntry[] {
		if (tonneos.enabled) {
			return [{ label: m.tonneos_users(), icon: 'lock', disabled: true, run: () => {} }];
		}
		if (locked(user)) {
			return [
				{
					label: m.admin_users_demo_locked(),
					icon: 'lock',
					disabled: true,
					run: () => {}
				}
			];
		}
		const items: MenuEntry[] = [
			{
				label: m.admin_users_reset(),
				icon: { path: adminIcons.key },
				run: () => (resetting = user)
			},
			{
				// For whoever lost both the phone and the recovery codes.
				label: m.admin_users_totp(),
				icon: 'lock',
				run: () => (confirming = { kind: 'totp', user })
			}
		];
		if (canChangeRoleOrStatus(user, me)) {
			items.push({
				label: user.isActive ? m.admin_users_deactivate() : m.admin_users_activate(),
				icon: { path: user.isActive ? adminIcons.personOff : adminIcons.personCheck },
				run: () => setActive(user, !user.isActive)
			});
		}
		if (canPromote(user, me)) {
			items.push({
				label: m.admin_users_promote(),
				icon: 'shield',
				run: () => (confirming = { kind: 'promote', user })
			});
		}
		if (canDelete(user, me)) {
			// Destructive, after a rule.
			items.push({ kind: 'separator', id: 'danger' });
			items.push({
				label: m.admin_core_delete(),
				icon: 'delete',
				danger: true,
				run: () => (confirming = { kind: 'delete', user })
			});
		}
		return items;
	}

	function sortLabel(key: UserSortKey) {
		if (sort.key !== key) return undefined;
		return sort.direction === 'asc' ? 'ascending' : 'descending';
	}
</script>

<AdminPage
	title={m.admin_users()}
	description={m.admin_users_description()}
	onrefresh={refreshPage}
	{refreshing}
>
	{#snippet actions()}
		{#if tonneos.enabled}
			<a class="btn" href={tonneosHref('/usuarios')}>{m.tonneos_users_open()}</a>
		{:else}
			<button type="button" class="btn primary" onclick={() => (editing = { user: null })}>
				<Icon path={adminIcons.personAdd} size={18} />
				{m.admin_users_new()}
			</button>
		{/if}
	{/snippet}
	{#snippet toolbar()}
		<label class="search">
			<span class="visually-hidden">{m.admin_users_search()}</span>
			<Icon name="search" size={18} />
			<input class="bare" type="search" placeholder={m.admin_users_search()} bind:value={search} />
		</label>
		<div class="filters" role="group" aria-label={m.admin_users_filter()}>
			{#each filters as { value, label, total } (value)}
				<button
					type="button"
					aria-pressed={filter === value}
					class="chip"
					onclick={() => (filter = value)}
				>
					{label} <span class="n num">{count(total)}</span>
				</button>
			{/each}
		</div>
	{/snippet}

	{#if demo.readOnly}
		<p class="notice warning"><Icon name="lock" size={18} />{m.admin_users_demo()}</p>
	{/if}

	{#if usersQuery.isPending}
		<div class="table-wrap"><Skeleton variant="rows" count={4} /></div>
	{:else if usersQuery.isError}
		<p class="notice danger" role="alert">{m.error_loading()}</p>
	{:else}
		<div class="table-wrap">
			<table class="data">
				<caption class="visually-hidden">{m.admin_users()}</caption>
				<thead>
					<tr>
						{#each columns as column (column.key)}
							<th scope="col" class={column.class} aria-sort={sortLabel(column.key)}>
								<button
									type="button"
									class="sort"
									onclick={() => (sort = nextSort(sort, column.key))}
								>
									{column.label()}
									{#if sort.key === column.key}
										<Icon
											path={sort.direction === 'asc' ? adminIcons.arrowUp : adminIcons.arrowDown}
											size={14}
										/>
									{/if}
								</button>
							</th>
						{/each}
						<th scope="col" class="actions-col">
							<span class="visually-hidden">{m.admin_core_actions()}</span>
						</th>
					</tr>
				</thead>
				<tbody>
					{#each rows as user (user.id)}
						{@const share = quotaShare(user.usedBytes, user.storageQuotaBytes)}
						{@const level = quotaLevel(user.usedBytes, user.storageQuotaBytes)}
						{@const isMe = user.id === me?.id}
						<tr class:inactive={!user.isActive}>
							<td>
								<div class="who">
									<span class="avatar" class:admin={user.role === 'Admin'} aria-hidden="true">
										{initials(user)}
									</span>
									<div class="names">
										<button
											type="button"
											class="name"
											title={locked(user)
												? m.admin_users_demo_locked()
												: m.admin_users_edit_named({ name: user.username })}
											disabled={locked(user)}
											onclick={() => (editing = { user })}
										>
											{displayName(user)}
										</button>
										<span class="sub muted">
											{displayName(user) !== user.username
												? `@${user.username} · ${user.email}`
												: user.email}
										</span>
									</div>
									{#if isMe}<span class="chip tag">{m.admin_users_you()}</span>{/if}
									<span class="inline">
										{#if user.isPrimaryAdmin}
											<span class="chip tag accent">{m.admin_users_primary()}</span>
										{:else if user.role === 'Admin'}
											<span class="chip tag accent">{m.admin_core_role_admin()}</span>
										{/if}
										{#if !user.isActive}
											<span class="chip tag">{m.admin_users_inactive()}</span>
										{/if}
									</span>
								</div>
							</td>
							<td class="role-col">
								<div class="role">
									<span class="chip tag" class:accent={user.role === 'Admin'}>
										{#if user.role === 'Admin'}<Icon name="shield" size={14} />{/if}
										{user.role === 'Admin' ? m.admin_core_role_admin() : m.admin_core_role_user()}
									</span>
									{#if user.isPrimaryAdmin}
										<span class="chip tag" title={m.admin_users_primary_hint()}>
											{m.admin_users_primary()}
										</span>
									{/if}
								</div>
							</td>
							<td class="status-col">
								<span class="chip tag" class:success={user.isActive}>
									<span class="status-dot" aria-hidden="true"></span>
									{user.isActive ? m.admin_users_active() : m.admin_users_inactive()}
								</span>
							</td>
							<td class="storage">
								{#if user.usedBytes !== null}
									<span class="num">{formatBytes(user.usedBytes)}</span>
									{#if user.storageQuotaBytes}
										<span class="muted"> / {formatBytes(user.storageQuotaBytes)}</span>
									{/if}
								{:else}
									<span class="muted">—</span>
								{/if}
								{#if share !== null}
									<div
										class="bar"
										class:warning={level === 'warning'}
										class:danger={level === 'over'}
										role="meter"
										aria-valuemin="0"
										aria-valuemax="100"
										aria-valuenow={Math.round(share * 100)}
										aria-label={m.admin_users_quota_used({ name: user.username })}
									>
										<span style:width="{share * 100}%"></span>
									</div>
									{#if level === 'over'}
										<span class="small danger-text">{m.admin_users_quota_over()}</span>
									{/if}
								{:else if user.usedBytes !== null}
									<span class="muted small"> · {m.admin_users_no_quota()}</span>
								{/if}
							</td>
							<td class="wide nowrap">
								{#if user.lastLoginAt}
									<time datetime={user.lastLoginAt} title={localDateTime(user.lastLoginAt)}>
										{relativeTime(user.lastLoginAt)}
									</time>
								{:else}
									<span class="muted">{m.admin_users_never()}</span>
								{/if}
							</td>
							<td class="wider">
								{#if user.createdAt}<time datetime={user.createdAt}>
										{localDate(user.createdAt)}
									</time>{/if}
							</td>
							<td class="actions-col">
								<div class="row-actions">
									<button
										type="button"
										class="btn sm ghost"
										aria-label={m.admin_users_edit_named({ name: user.username })}
										title={locked(user) ? m.admin_users_demo_locked() : undefined}
										disabled={locked(user)}
										onclick={() => (editing = { user })}
									>
										<Icon name="edit" size={18} />
										{m.admin_core_edit()}
									</button>
									<PopupMenu
										label={m.admin_users_more({ name: user.username })}
										items={menuItems(user)}
										triggerClass="icon-btn sm"
									/>
								</div>
							</td>
						</tr>
					{:else}
						<tr>
							<td colspan={columns.length + 1} class="empty muted">
								{users.length ? m.admin_users_no_match() : m.admin_users_empty()}
							</td>
						</tr>
					{/each}
				</tbody>
			</table>
		</div>
		<p class="muted small" aria-live="polite">
			{m.admin_users_summary({ shown: rows.length, total: users.length })}
		</p>
	{/if}

	<UserDialog
		open={editing !== null}
		user={editing?.user ?? null}
		{me}
		demo={demo.readOnly}
		onclose={() => (editing = null)}
		onsaved={saved}
	/>

	<ResetPasswordDialog
		user={resetting}
		onclose={() => (resetting = null)}
		ondone={(user) => {
			resetting = null;
			toasts.show(m.admin_users_reset_done({ name: user.username ?? '' }));
		}}
	/>

	<ConfirmDialog
		open={confirming !== null}
		title={confirming?.kind === 'promote'
			? m.admin_users_promote_title()
			: confirming?.kind === 'totp'
				? m.admin_users_totp()
				: m.admin_users_delete_title()}
		confirmLabel={confirming?.kind === 'promote'
			? m.admin_users_promote_confirm()
			: confirming?.kind === 'totp'
				? m.admin_users_totp_confirm()
				: m.admin_core_delete()}
		danger={confirming?.kind === 'delete'}
		{busy}
		onconfirm={confirm}
		onclose={() => (confirming = null)}
	>
		{#if confirming?.kind === 'totp'}
			<p>{m.admin_users_totp_body({ name: confirming.user.username })}</p>
		{:else if confirming?.kind === 'promote'}
			<p>{m.admin_users_promote_body({ name: confirming.user.username })}</p>
			<p class="muted small">{m.admin_users_promote_note()}</p>
		{:else if confirming}
			<p>{m.admin_users_delete_body({ name: confirming.user.username })}</p>
			<p class="muted small">{m.admin_users_delete_note()}</p>
		{/if}
	</ConfirmDialog>
</AdminPage>

<style>
	.search {
		flex: 1 1 260px;
		max-width: 420px;
		display: flex;
		align-items: center;
		gap: var(--space-2);
		min-height: var(--control-h);
		padding: 0 var(--space-3);
		border: 1px solid var(--color-border-strong);
		border-radius: var(--radius-control);
		background: var(--color-bg);
		color: var(--color-text-muted);
	}

	.search:focus-within {
		border-color: var(--color-focus);
		box-shadow: 0 0 0 1px var(--color-focus);
	}

	.search input {
		flex: 1;
		min-width: 0;
		min-height: calc(var(--control-h) - 2px);
		padding: 0;
		border: 0;
		background: transparent;
		outline: none;
		color: var(--color-text);
		font-size: var(--font-size-sm);
	}

	.filters {
		display: flex;
		flex-wrap: wrap;
		gap: var(--space-2);
	}

	.n {
		color: var(--color-text-muted);
	}

	th .sort {
		display: inline-flex;
		align-items: center;
		gap: 2px;
		padding: 0;
		border: 0;
		background: none;
		font: inherit;
		letter-spacing: inherit;
		text-transform: inherit;
		color: inherit;
		cursor: pointer;
	}

	th[aria-sort] {
		color: var(--color-text);
	}

	.who {
		display: flex;
		align-items: center;
		gap: var(--space-3);
		min-width: 220px;
	}

	.avatar {
		flex: none;
		display: grid;
		place-items: center;
		width: 34px;
		height: 34px;
		border-radius: 50%;
		background: var(--color-brand-tile);
		box-shadow: inset 0 0 0 1px var(--color-brand-ring);
		color: var(--color-text);
		font-size: var(--font-size-xs);
		font-weight: 700;
	}

	.avatar.admin {
		background: var(--color-accent);
		box-shadow: none;
		color: var(--color-accent-text);
	}

	.status-dot {
		width: 6px;
		height: 6px;
		border-radius: 50%;
		background: currentColor;
	}

	.names {
		display: grid;
		min-width: 120px;
	}

	.inline {
		display: none;
		flex-wrap: wrap;
		gap: 4px;
	}

	.name {
		justify-self: start;
		max-width: 100%;
		padding: 0;
		border: 0;
		background: none;
		font-weight: 600;
		text-align: left;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		cursor: pointer;
	}

	.name:hover:not(:disabled) {
		text-decoration: underline;
	}

	.name:disabled {
		color: inherit;
		cursor: default;
	}

	.sub {
		font-size: var(--font-size-xs);
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	tr.inactive .names,
	tr.inactive .avatar {
		opacity: 0.6;
	}

	.storage {
		min-width: 150px;
		white-space: nowrap;
	}

	.storage .bar {
		margin-top: 4px;
		max-width: 160px;
	}

	.danger-text {
		display: block;
		color: var(--color-danger);
	}

	.role {
		display: flex;
		flex-wrap: wrap;
		gap: 4px;
	}

	.nowrap {
		white-space: nowrap;
	}

	.actions-col {
		width: 1%;
		white-space: nowrap;
	}

	.row-actions {
		display: flex;
		align-items: center;
		justify-content: flex-end;
		gap: var(--space-1);
	}

	.empty {
		padding: var(--space-6);
		text-align: center;
	}

	p {
		margin: 0;
	}

	@media (max-width: 1280px) {
		.wider {
			display: none;
		}
	}

	@media (max-width: 1100px) {
		.wide,
		.status-col,
		.role-col {
			display: none;
		}

		.inline {
			display: flex;
		}

		.storage {
			min-width: 110px;
		}

		.storage .bar {
			max-width: 110px;
		}

		.who {
			min-width: 200px;
		}

		table.data :is(th, td) {
			padding-inline: var(--space-2);
		}
	}
</style>
