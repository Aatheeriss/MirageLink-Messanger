# AGENTS.md — Android Messenger (Java + MVVM)

## Stack
- Android Studio, Java
- Architecture: MVVM
- UI: XML + RecyclerView
- Network: Retrofit + OkHttp
- JSON: Gson
- Async: Executors + LiveData

## Code rules
- No business logic in Activities: only UI + observing ViewModel.
- All Supabase calls are in Repository layer.
- Repositories must expose results via callbacks or LiveData.
- Always handle errors (HTTP errors, network timeouts, nulls).
- Keep models as simple POJOs with Gson annotations if needed.

## Modules
- data/supabase: SupabaseClient, AuthApi, PostgrestApi, StorageApi
- data/repo: AuthRepository, ChatRepository, ProfileRepository
- model: Profile, Chat, Message, ChatMember
- ui: LoginActivity, RegisterActivity, UsersActivity, ChatListActivity, ChatActivity
- viewmodel: AuthViewModel, UsersViewModel, ChatListViewModel, ChatViewModel

## Security rules
- Never store service_role key in the app.
- Use anon key only.
- Access control must rely on RLS in Supabase.
- Always send JWT access token in Authorization: Bearer header.

## Naming
- Classes: PascalCase
- Methods/vars: camelCase
- Use meaningful names; no single-letter vars except loops.
