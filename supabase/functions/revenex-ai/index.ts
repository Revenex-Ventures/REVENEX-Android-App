import {createAssistantDependencies,handleAssistantRequest} from './core.mjs';
import {ASSISTANT_PROMPT} from './prompt.mjs';
Deno.serve((request:Request)=>handleAssistantRequest(request,createAssistantDependencies({
 SUPABASE_URL:Deno.env.get('SUPABASE_URL'),SUPABASE_ANON_KEY:Deno.env.get('SUPABASE_ANON_KEY'),
 OPENAI_API_KEY:Deno.env.get('OPENAI_API_KEY'),OPENAI_MODEL:Deno.env.get('OPENAI_MODEL'),
 REVENEX_AI_ENABLED:Deno.env.get('REVENEX_AI_ENABLED')
},ASSISTANT_PROMPT)));
