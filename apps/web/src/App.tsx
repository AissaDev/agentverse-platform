import { useEffect, useState } from "react";
import type { FormEvent } from "react";

type Resource = {
  id: string;
  slug: string;
  name: string;
  description: string;
  resourceType: string;
  provider: string;
  protocol: string;
  homepageUrl: string | null;
  endpointUrl: string | null;
  sourceUrl: string;
  capabilities: string[];
  verificationStatus: string;
};

type ResourcePage = {
  content: Resource[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

const filters = [
  { value: "", label: "All resources" },
  { value: "MCP_SERVER", label: "MCP tools" },
  { value: "A2A_AGENT", label: "Agents" },
  { value: "OPENAPI_API", label: "APIs" },
];

function labelForType(type: string) {
  return (
    {
      MCP_SERVER: "MCP SERVER",
      A2A_AGENT: "A2A AGENT",
      OPENAPI_API: "OPENAPI API",
    }[type] ?? type
  );
}

export default function App() {
  const [query, setQuery] = useState("");
  const [type, setType] = useState("");
  const [data, setData] = useState<ResourcePage | null>(null);
  const [selectedResource, setSelectedResource] = useState<Resource | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  async function loadResources(search = query, resourceType = type) {
    setLoading(true);
    setError("");
    const params = new URLSearchParams({ page: "0", size: "30" });
    if (search.trim()) params.set("query", search.trim());
    if (resourceType) params.set("type", resourceType);

    try {
      const response = await fetch("/api/v1/resources?" + params.toString());
      if (!response.ok) throw new Error("Discovery API returned HTTP " + response.status);
      setData((await response.json()) as ResourcePage);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unable to load discovery results.");
      setData(null);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadResources("", "");
    // Initial load only; form and filter changes explicitly trigger subsequent searches.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void loadResources(query, type);
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="/" aria-label="AgentVerse home">
          <span className="brand-mark">A</span>
          <span>agent<span className="brand-accent">verse</span></span>
        </a>
        <p className="nav-label">DISCOVERY</p>
        <a className="nav-item active" href="#search"><span>⌕</span> Universal Search</a>
        <a className="nav-item" href="#agents"><span>◎</span> Agents</a>
        <a className="nav-item" href="#tools"><span>⌘</span> MCP &amp; Tools</a>
        <a className="nav-item" href="#apis"><span>⌁</span> APIs</a>
        <p className="nav-label second-label">WORKSPACE</p>
        <a className="nav-item" href="#browser"><span>▣</span> Agent Browser <span className="nav-pill">Planned</span></a>
        <a className="nav-item" href="#store"><span>◇</span> Agent Store <span className="nav-pill">Planned</span></a>
        <div className="sidebar-bottom">
          <div className="status-indicator"><span /> Discovery API · local</div>
          <div className="sidebar-foot">AgentVerse Platform<br /><span>Development build · Demo data</span></div>
        </div>
      </aside>

      <main className="main-content" id="search">
        <header className="topbar">
          <div className="breadcrumb">Discovery <span>/</span> Universal Search</div>
          <div className="topbar-right"><span className="private-badge">DEVELOPER PREVIEW</span><div className="avatar">AV</div></div>
        </header>

        <section className="hero">
          <div className="eyebrow"><span className="eyebrow-dot" /> THE OPEN AGENT ECOSYSTEM</div>
          <h1>Find the right agent<br />for <span>any task.</span></h1>
          <p className="hero-copy">Search across agents, MCP tools and APIs. One discovery layer for a connected AI ecosystem.</p>
          <form className="search-form" onSubmit={handleSubmit}>
            <span className="search-icon">⌕</span>
            <input
              aria-label="Search agents and tools"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Search capabilities, tools, agents or APIs…"
            />
            <button type="submit" disabled={loading}>{loading ? "Searching…" : "Search"} <span>↗</span></button>
          </form>
          <div className="search-hints">
            <span>TRY:</span>
            <button type="button" onClick={() => { setQuery("documentation"); void loadResources("documentation", type); }}>Documentation search</button>
            <i>·</i>
            <button type="button" onClick={() => { setQuery("weather"); void loadResources("weather", type); }}>Weather tools</button>
            <i>·</i>
            <button type="button" onClick={() => { setQuery("product"); void loadResources("product", type); }}>Product APIs</button>
          </div>
        </section>

        <section className="stats-grid" aria-label="Discovery summary">
          <article className="stat-card"><span className="stat-label">INDEXED RESOURCES</span><strong>{data?.totalElements ?? "—"}</strong><span className="stat-note">Local demo catalogue records</span></article>
          <article className="stat-card"><span className="stat-label">RESOURCE TYPES</span><strong>03</strong><span className="stat-note">Agents · MCP · APIs</span></article>
          <article className="stat-card"><span className="stat-label">LIVE CONNECTIVITY</span><strong className="stat-muted">Not tested</strong><span className="stat-note">Demo records are not live endpoints</span></article>
        </section>

        <section className="results-section">
          <div className="results-heading">
            <div><h2>Explore resources</h2><p>Discoverable capabilities from your indexed sources.</p></div>
            <label className="filter-label">TYPE
              <select aria-label="Filter by resource type" value={type} onChange={(event) => { setType(event.target.value); void loadResources(query, event.target.value); }}>
                {filters.map((filter) => <option key={filter.value} value={filter.value}>{filter.label}</option>)}
              </select>
            </label>
          </div>

          {error && <div className="notice error" role="alert">{error}. Start the API and database, then refresh.</div>}
          {loading && <div className="notice" role="status">Searching the local demo registry…</div>}
          {!loading && !error && data?.content.length === 0 && <div className="notice">No resources found. Try another query or resource type.</div>}

          <div className="resource-list">
            {data?.content.map((resource) => (
              <article className="resource-card" key={resource.id}>
                <div className={"resource-icon " + resource.resourceType.toLowerCase()}>
                  {resource.resourceType === "MCP_SERVER" ? "⌘" : resource.resourceType === "A2A_AGENT" ? "◎" : "⌁"}
                </div>
                <div className="resource-main">
                  <div className="resource-meta"><span>{labelForType(resource.resourceType)}</span><i>·</i><span>{resource.protocol}</span></div>
                  <h3>{resource.name}</h3>
                  <p>{resource.description}</p>
                  <div className="capabilities">{resource.capabilities.slice(0, 3).map((capability) => <span key={capability}>{capability}</span>)}</div>
                  <div className="resource-source">Provider: {resource.provider} <span>·</span> Source: {resource.sourceUrl}</div>
                </div>
                <div className="resource-side">
                  <span className="demo-status">{resource.verificationStatus}</span>
                  <button className="details-button" type="button" onClick={() => setSelectedResource(resource)}>Details <span>↗</span></button>
                </div>
              </article>
            ))}
          </div>
        </section>
        <footer>AgentVerse indexes resource descriptions. A listing does not mean an endpoint is live, verified or authorized for use.</footer>
      </main>

      {selectedResource && (
        <div className="modal-backdrop" role="presentation" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setSelectedResource(null);
        }}>
          <section className="detail-panel" role="dialog" aria-modal="true" aria-labelledby="detail-title">
            <div className="detail-header">
              <div><span className="resource-meta">{labelForType(selectedResource.resourceType)}</span><h2 id="detail-title">{selectedResource.name}</h2></div>
              <button className="close-button" type="button" aria-label="Close details" onClick={() => setSelectedResource(null)}>×</button>
            </div>
            <p>{selectedResource.description}</p>
            <dl>
              <dt>Provider</dt><dd>{selectedResource.provider}</dd>
              <dt>Protocol</dt><dd>{selectedResource.protocol}</dd>
              <dt>Discovery status</dt><dd>{selectedResource.verificationStatus}</dd>
              <dt>Source URL</dt><dd className="long-value">{selectedResource.sourceUrl}</dd>
              <dt>Endpoint URL</dt><dd className="long-value">{selectedResource.endpointUrl ?? "No endpoint declared"}</dd>
            </dl>
            <div className="notice">Connection is not available in this initial release. The resource is indexed metadata, not a verified live service.</div>
            <button className="details-button" type="button" onClick={() => setSelectedResource(null)}>Close details</button>
          </section>
        </div>
      )}
    </div>
  );
}
