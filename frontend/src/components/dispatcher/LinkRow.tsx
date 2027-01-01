import { useState } from 'react'
import { Button } from '../ui'

/** A link for one party. Copying needs HTTPS or localhost; otherwise the text can be selected. */
export function LinkRow({ path, label }: { path: string; label: string }) {
  const [copied, setCopied] = useState<'YES' | 'FAILED' | null>(null)
  const url = `${window.location.origin}${path}`

  async function copy() {
    try {
      await navigator.clipboard.writeText(url)
      setCopied('YES')
    } catch {
      setCopied('FAILED')
    }
  }

  return (
    <div className="mt-1 flex items-center gap-2">
      <a
        href={path}
        target="_blank"
        rel="noreferrer"
        title={url}
        className="min-w-0 truncate text-sky-300 underline"
      >
        {url}
      </a>
      <Button
        size="small"
        className="shrink-0"
        aria-label={`Copy the ${label} link`}
        onClick={copy}
      >
        {copied === 'YES' ? 'Copied' : 'Copy'}
      </Button>
      {copied === 'FAILED' && (
        <span role="status" className="shrink-0 text-xs text-amber-200">
          Select it to copy
        </span>
      )}
    </div>
  )
}
